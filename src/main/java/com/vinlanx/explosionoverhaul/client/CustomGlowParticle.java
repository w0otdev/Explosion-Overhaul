package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.Config;
import com.vinlanx.explosionoverhaul.CustomGlowParticleOptions;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class CustomGlowParticle extends SingleQuadParticle {
   private final float power;
   private final float initialQuadSize;
   private final int animationDuration;
   private final int animationType;
   private final float maxRadius;
   private final float currentHeightPercent;
   private final int peakFireEndTick;
   private final int fireTransitionEndTick;
   private final int smokeStartTick;
   private static final int GLOW_FRAME_COUNT = 239;
   private static final int SGLOW_FRAME_COUNT = 224;
   private int baseSheetIndex;
   private int baseFrameOnSheet;
   private int emissiveSheetIndex;
   private int emissiveFrameOnSheet;

   public CustomGlowParticle(
      ClientLevel pLevel, double pX, double pY, double pZ, double pXSpeed, double pYSpeed, double pZSpeed, CustomGlowParticleOptions options, SpriteSet sprites
   ) {
      super(pLevel, pX, pY, pZ, pXSpeed, pYSpeed, pZSpeed, sprites.first());
      this.friction = 0.98F;
      this.gravity = 0.0F;
      this.xd = pXSpeed;
      this.yd = pYSpeed;
      this.zd = pZSpeed;
      this.power = options.getPower();
      this.initialQuadSize = options.getScale();
      this.animationType = options.getAnimationType();
      this.quadSize = this.initialQuadSize;
      this.maxRadius = options.getMaxRadius();
      this.currentHeightPercent = options.getHeightPercent();

      int fadeOutDurationTicks;
      if (this.power <= 1.0F) {
         this.animationDuration = 40;
         fadeOutDurationTicks = 40;
      } else if (this.power <= 10.0F) {
         this.animationDuration = this.interpolate(this.power, 1.0F, 40.0F, 10.0F, 100.0F);
         fadeOutDurationTicks = this.interpolate(this.power, 1.0F, 40.0F, 10.0F, 60.0F);
      } else if (this.power <= 60.0F) {
         this.animationDuration = this.interpolate(this.power, 10.0F, 100.0F, 60.0F, 140.0F);
         fadeOutDurationTicks = this.interpolate(this.power, 10.0F, 60.0F, 60.0F, 80.0F);
      } else if (this.power <= 100.0F) {
         this.animationDuration = this.interpolate(this.power, 60.0F, 140.0F, 100.0F, 200.0F);
         fadeOutDurationTicks = this.interpolate(this.power, 60.0F, 80.0F, 100.0F, 120.0F);
      } else {
         this.animationDuration = 200;
         fadeOutDurationTicks = 120;
      }

      this.lifetime = this.animationDuration + fadeOutDurationTicks;
      float powerFraction = Mth.clamp(this.power / 100.0F, 0.0F, 1.0F);
      float totalFirePercent = Mth.lerp(powerFraction, 0.02F, 0.2F);
      float cooldownToSmokePercent = Mth.lerp(powerFraction, 0.04F, 0.08F);
      int totalFireDuration = (int)(this.lifetime * totalFirePercent);
      this.peakFireEndTick = (int)(totalFireDuration * 0.9F);
      this.fireTransitionEndTick = totalFireDuration;
      int cooldownDuration = (int)(this.lifetime * cooldownToSmokePercent);
      this.smokeStartTick = this.fireTransitionEndTick + cooldownDuration;

      if (Config.CLIENT.particleRenderMode.get() == Config.Client.ParticleRenderMode.VANILA) {
         this.alpha = 1.0F;
         this.rCol = 1.0F;
         this.gCol = 0.85F;
         this.bCol = 0.5F;
      } else {
         this.rCol = 1.0F;
         this.gCol = 1.0F;
         this.bCol = 1.0F;
         this.alpha = 1.0F;
      }
   }

   @Override
   public void tick() {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      if (this.age++ >= this.lifetime) {
         this.remove();
      } else {
         Config.Client.ParticleRenderMode mode = Config.CLIENT.particleRenderMode.get();
         if (mode == Config.Client.ParticleRenderMode.VANILA) {
            this.tickVanila();
         } else if (mode == Config.Client.ParticleRenderMode.REALISTIC_2) {
            this.tickRealistic2();
         } else {
            this.tickRealistic();
         }

         this.move(this.xd, this.yd, this.zd);
         this.xd *= this.friction;
         this.yd *= this.friction;
         this.zd *= this.friction;

         float heightPercent = this.updateHeightPercent();
         Vec3 direction = ExplosionWindController.getWindDirection();
         if (direction != Vec3.ZERO) {
            double targetSpeed = ExplosionWindController.computeGlowSpeed(heightPercent);
            if (targetSpeed > 0.0) {
               double targetX = direction.x * targetSpeed;
               double targetZ = direction.z * targetSpeed;
               this.xd += (targetX - this.xd) * 0.1;
               this.zd += (targetZ - this.zd) * 0.1;
            }
         }
      }
   }

   private void tickVanila() {
      this.baseSheetIndex = 0;
      this.quadSize = this.initialQuadSize;
      if (this.age < this.peakFireEndTick) {
         this.alpha = 1.0F;
         this.rCol = 1.0F;
         this.gCol = 0.85F;
         this.bCol = 0.5F;
      } else if (this.age < this.fireTransitionEndTick) {
         float progress = (float)(this.age - this.peakFireEndTick) / Math.max(1, this.fireTransitionEndTick - this.peakFireEndTick);
         this.alpha = 1.0F;
         this.rCol = 1.0F;
         this.gCol = Mth.lerp(progress, 0.85F, 0.5F);
         this.bCol = Mth.lerp(progress, 0.5F, 0.1F);
      } else if (this.age < this.smokeStartTick) {
         float progress = (float)(this.age - this.fireTransitionEndTick) / Math.max(1, this.smokeStartTick - this.fireTransitionEndTick);
         float smokeCol = 0.15F;
         this.rCol = Mth.lerp(progress, 1.0F, smokeCol + 0.1F);
         this.gCol = Mth.lerp(progress, 0.5F, smokeCol);
         this.bCol = Mth.lerp(progress, 0.1F, smokeCol);
         this.alpha = Mth.lerp(progress, 1.0F, 0.9F);
      } else {
         float progress = (float)(this.age - this.smokeStartTick) / Math.max(1, this.lifetime - this.smokeStartTick);
         float finalSmokeCol = 0.05F;
         this.rCol = this.gCol = this.bCol = Mth.lerp(progress, 0.15F, finalSmokeCol);
         this.alpha = 0.9F * (1.0F - progress * progress * progress);
      }
   }

   private void tickRealistic2() {
      this.quadSize = this.initialQuadSize * 2.0F;
      updateRealisticFrames();
   }

   private void tickRealistic() {
      updateRealisticFrames();
   }

   private void updateRealisticFrames() {
      int frameCountForAnim;
      int baseSheetStart;
      int emissiveSheetStart;
      if (this.animationType == 2) {
         frameCountForAnim = SGLOW_FRAME_COUNT;
         baseSheetStart = 18;
         emissiveSheetStart = 22;
      } else if (this.animationType == 1) {
         frameCountForAnim = GLOW_FRAME_COUNT;
         baseSheetStart = 10;
         emissiveSheetStart = 14;
      } else {
         frameCountForAnim = GLOW_FRAME_COUNT;
         baseSheetStart = 2;
         emissiveSheetStart = 6;
      }

      int frameIndex;
      if (this.age < this.animationDuration) {
         float animProgress = (float)this.age / Math.max(1, this.animationDuration);
         float easedProgress = 1.0F - (float)Math.pow(1.0F - animProgress, 3.0);
         frameIndex = (int)(easedProgress * (frameCountForAnim - 1));
         this.alpha = 1.0F;
      } else {
         frameIndex = frameCountForAnim - 1;
         int fadeDuration = Math.max(1, this.lifetime - this.animationDuration);
         int ageInFade = this.age - this.animationDuration;
         this.alpha = Math.max(0.0F, 1.0F - (float)ageInFade / fadeDuration);
      }

      frameIndex = Mth.clamp(frameIndex, 0, frameCountForAnim - 1);
      this.baseSheetIndex = baseSheetStart + frameIndex / 64;
      this.baseFrameOnSheet = frameIndex % 64;
      this.emissiveSheetIndex = emissiveSheetStart + frameIndex / 64;
      this.emissiveFrameOnSheet = frameIndex % 64;
   }

   @Override
   protected SingleQuadParticle.Layer getLayer() {
      return ExplosionTextureManager.getInstance().getLayer(this.baseSheetIndex);
   }

   @Override
   public void extract(QuadParticleRenderState state, Camera camera, float partialTicks) {
      if (this.alpha <= 0.0F) {
         return;
      }

      Vec3 camPos = camera.position();
      float rx = (float)(Mth.lerp(partialTicks, this.xo, this.x) - camPos.x());
      float ry = (float)(Mth.lerp(partialTicks, this.yo, this.y) - camPos.y());
      float rz = (float)(Mth.lerp(partialTicks, this.zo, this.z) - camPos.z());

      Quaternionf quaternion = new Quaternionf();
      this.getFacingCameraMode().setRotation(quaternion, camera, partialTicks);
      if (this.roll != 0.0F) {
         quaternion.rotateZ(Mth.lerp(partialTicks, this.oRoll, this.roll));
      }

      float size = this.getQuadSize(partialTicks);
      int worldLight = this.getLightCoords(partialTicks);
      int fullBright = 15728880;
      Config.Client.ParticleRenderMode mode = Config.CLIENT.particleRenderMode.get();

      float u0, u1, v0, v1;
      if (mode == Config.Client.ParticleRenderMode.VANILA) {
         u0 = 0.0F;
         v0 = 0.0F;
         u1 = 1.0F;
         v1 = 1.0F;
      } else {
         int col = this.baseFrameOnSheet % 8;
         int row = this.baseFrameOnSheet / 8;
         u0 = col * 0.125F;
         v0 = row * 0.125F;
         u1 = u0 + 0.125F;
         v1 = v0 + 0.125F;
      }

      int baseColor = ARGB.colorFromFloat(this.alpha, this.rCol, this.gCol, this.bCol);
      SingleQuadParticle.Layer baseLayer = ExplosionTextureManager.getInstance().getLayer(this.baseSheetIndex);
      state.add(baseLayer, rx, ry, rz, quaternion.x, quaternion.y, quaternion.z, quaternion.w, size, u0, u1, v0, v1, baseColor, worldLight);

      if (mode == Config.Client.ParticleRenderMode.REALISTIC || mode == Config.Client.ParticleRenderMode.REALISTIC_2) {
         int colE = this.emissiveFrameOnSheet % 8;
         int rowE = this.emissiveFrameOnSheet / 8;
         float eu0 = colE * 0.125F;
         float ev0 = rowE * 0.125F;
         float eu1 = eu0 + 0.125F;
         float ev1 = ev0 + 0.125F;
         SingleQuadParticle.Layer emissiveLayer = ExplosionTextureManager.getInstance().getLayer(this.emissiveSheetIndex);
         state.add(emissiveLayer, rx, ry, rz, quaternion.x, quaternion.y, quaternion.z, quaternion.w, size, eu0, eu1, ev0, ev1, baseColor, fullBright);
      } else if (this.age < this.smokeStartTick) {
         int emissiveColor = ARGB.colorFromFloat(this.alpha * 0.8F, this.rCol, this.gCol, this.bCol);
         SingleQuadParticle.Layer emissiveLayer = ExplosionTextureManager.getInstance().getLayer(ExplosionTextureManager.INDEX_SOFT_GLOW_E);
         state.add(emissiveLayer, rx, ry, rz, quaternion.x, quaternion.y, quaternion.z, quaternion.w, size, 0.0F, 1.0F, 0.0F, 1.0F, emissiveColor, fullBright);
      }
   }

   private int interpolate(float power, float p1, float v1, float p2, float v2) {
      if (p2 == p1) {
         return (int)v1;
      }
      float fraction = (power - p1) / (p2 - p1);
      return (int)(v1 + fraction * (v2 - v1));
   }

   private float updateHeightPercent() {
      return this.maxRadius <= 0.0F ? 0.5F : Math.max(0.25F, this.currentHeightPercent);
   }

   @Override
   public int getLightCoords(float partialTick) {
      if (Config.CLIENT.particleRenderMode.get() == Config.Client.ParticleRenderMode.VANILA) {
         float currentAge = this.age + partialTick;
         if (currentAge < this.fireTransitionEndTick) {
            return 15728880;
         }
         if (currentAge > this.smokeStartTick) {
            return super.getLightCoords(partialTick);
         }
         float progress = (currentAge - this.fireTransitionEndTick) / Math.max(1, this.smokeStartTick - this.fireTransitionEndTick);
         int packedAmbient = super.getLightCoords(partialTick);
         int skyLightAmbient = packedAmbient >> 20 & 15;
         int blockLightAmbient = packedAmbient >> 4 & 15;
         int skyLightCurrent = (int)Mth.lerp(progress, 15.0F, skyLightAmbient);
         int blockLightCurrent = (int)Mth.lerp(progress, 15.0F, blockLightAmbient);
         return skyLightCurrent << 20 | blockLightCurrent << 4;
      }
      return super.getLightCoords(partialTick);
   }
}
