package com.vinlanx.explosionoverhaul.client;

import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.buffers.Std140SizeCalculator;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.vinlanx.explosionoverhaul.ExplosionOverhaul;
import java.nio.ByteBuffer;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MappableRingBuffer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.lwjgl.system.MemoryStack;

public class Blur {
   private static final int FADE_IN_TICKS = 40;
   private static final int FADE_OUT_TICKS = 100;
   private static Blur.Phase phase = Blur.Phase.IDLE;
   private static int holdTicks = 0;
   private static int ticksInPhase = 0;
   private static RenderTarget blurTarget;
   private static int lastWidth = -1;
   private static int lastHeight = -1;
   private static float currentIntensity = 0.0F;
   private static float targetIntensity = 1.0F;
   private static RenderPipeline pipeline;
   private static MappableRingBuffer uniformBuffer;
   private static int uniformSize;
   private static boolean shaderErrorLogged = false;

   public static boolean isActive() {
      return phase != Blur.Phase.IDLE;
   }

   public static float getCurrentIntensity() {
      return currentIntensity;
   }

   public static void start(int seconds) {
      start(seconds, 1.0F);
   }

   public static void start(int seconds, float intensity) {
      int newHoldTicks = Mth.clamp(seconds, 1, 100) * 20;
      float newIntensity = Mth.clamp(intensity, 0.0F, 1.0F);
      if (phase != Blur.Phase.IDLE) {
         targetIntensity = Mth.clamp(targetIntensity + newIntensity, 0.0F, 1.0F);
         holdTicks = Math.min(2000, holdTicks + newHoldTicks);
         if (phase == Blur.Phase.FADE_OUT) {
            phase = Blur.Phase.HOLD;
            ticksInPhase = 0;
         }
      } else {
         holdTicks = newHoldTicks;
         ticksInPhase = 0;
         targetIntensity = newIntensity;
         phase = Blur.Phase.FADE_IN;
         currentIntensity = 0.0F;
      }
   }

   public static void stop() {
      phase = Blur.Phase.IDLE;
      ticksInPhase = 0;
      holdTicks = 0;
      currentIntensity = 0.0F;
      targetIntensity = 0.0F;
   }

   public static void onClientTick() {
      Minecraft mc = Minecraft.getInstance();
      if (!mc.isPaused() && phase != Blur.Phase.IDLE) {
         ticksInPhase++;
         float intensity;
         switch (phase) {
            case FADE_IN -> {
               float tx = Math.min(1.0F, ticksInPhase / (float)FADE_IN_TICKS);
               intensity = easeOutCubic(tx) * targetIntensity;
               if (ticksInPhase >= FADE_IN_TICKS) {
                  phase = Blur.Phase.HOLD;
                  ticksInPhase = 0;
               }
            }
            case HOLD -> {
               intensity = targetIntensity;
               if (ticksInPhase >= holdTicks) {
                  phase = Blur.Phase.FADE_OUT;
                  ticksInPhase = 0;
               }
            }
            case FADE_OUT -> {
               float t = Math.min(1.0F, ticksInPhase / (float)FADE_OUT_TICKS);
               intensity = targetIntensity * (1.0F - easeInCubic(t));
               if (ticksInPhase >= FADE_OUT_TICKS) {
                  currentIntensity = 0.0F;
                  stop();
                  return;
               }
            }
            default -> intensity = 0.0F;
         }

         currentIntensity = intensity;
         if (mc.player != null) {
            ConcussionAudioEffect.updateHeartbeat(mc.player, currentIntensity);
         }
      }
   }

   public static void render() {
      if (phase == Blur.Phase.IDLE || currentIntensity <= 0.001F) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc == null) {
         return;
      }
      RenderTarget mainTarget = mc.gameRenderer.mainRenderTarget();
      if (mainTarget == null || mainTarget.getColorTextureView() == null) {
         return;
      }

      try {
         ensureResources(mainTarget.width, mainTarget.height);
         if (blurTarget == null || blurTarget.getColorTextureView() == null) {
            return;
         }

         CompiledRenderPipeline compiled = RenderSystem.getCompiledPipeline(pipeline);
         blurTarget.copyColorFrom(mainTarget);

         float clamped = Mth.clamp(currentIntensity, 0.0F, 1.0F);
         CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
         try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer data = Std140Builder.intoBuffer(stack.malloc(uniformSize))
               .putVec2(mainTarget.width, mainTarget.height)
               .putVec2(mainTarget.width, mainTarget.height)
               .putFloat(clamped)
               .putFloat(1.0E-5F)
               .putFloat(ConcussionAudioEffect.getCurrentHeartbeatVisual())
               .putFloat(clamped)
               .get();
            encoder.writeToBuffer(uniformBuffer.currentBuffer().slice(), data);
         }

         GpuSampler linearSampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
         try (RenderPass pass = encoder.createRenderPass(
            () -> "explosionoverhaul:concussion_blur",
            mainTarget.getColorTextureView(),
            Optional.empty(),
            null,
            OptionalDouble.empty()
         )) {
            pass.setPipeline(compiled);
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("InSampler", blurTarget.getColorTextureView(), linearSampler);
            pass.setUniform("BlurParams", uniformBuffer.currentBuffer());
            pass.draw(3, 1, 0, 0);
         }
         uniformBuffer.rotate();
      } catch (Throwable t) {
         if (!shaderErrorLogged) {
            shaderErrorLogged = true;
            ExplosionOverhaul.LOGGER.warn("Concussion blur post-effect failed on this GPU/driver, continuing without blur", t);
         }
      }
   }

   private static void ensureResources(int width, int height) {
      if (pipeline == null) {
         BindGroupLayout layout = BindGroupLayout.builder()
            .withUniform("InSampler", UniformType.COMBINED_IMAGE_SAMPLER)
            .withUniform("BlurParams", UniformType.UNIFORM_BUFFER)
            .build();
         pipeline = RenderPipeline.builder(RenderPipelines.POST_PROCESSING_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "pipeline/concussion_blur"))
            .withVertexShader(Identifier.withDefaultNamespace("core/screenquad"))
            .withFragmentShader(Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "post/concussion_blur"))
            .withBindGroupLayout(layout)
            .withColorTargetState(ColorTargetState.DEFAULT)
            .build();

         uniformSize = new Std140SizeCalculator()
            .putVec2()
            .putVec2()
            .putFloat()
            .putFloat()
            .putFloat()
            .putFloat()
            .get();
         uniformBuffer = new MappableRingBuffer(() -> "explosionoverhaul:blur_params", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, uniformSize);
      }

      if (blurTarget == null || width != lastWidth || height != lastHeight) {
         if (blurTarget != null) {
            blurTarget.destroyBuffers();
         }
         blurTarget = new TextureTarget("explosionoverhaul:blur_copy", width, height, GpuFormat.RGBA8_UNORM, null);
         lastWidth = width;
         lastHeight = height;
      }
   }

   private static float easeOutCubic(float t) {
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   private static float easeInCubic(float t) {
      return t * t * t;
   }

   private enum Phase {
      IDLE,
      FADE_IN,
      HOLD,
      FADE_OUT;
   }
}
