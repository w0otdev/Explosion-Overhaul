package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.Config;
import com.vinlanx.explosionoverhaul.ExplosionOverhaul;
import com.vinlanx.explosionoverhaul.ModParticles;
import com.vinlanx.explosionoverhaul.PlayTrackedSoundPacket;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class ClientEffects {
   private static final Identifier FLASH_TEXTURE = Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "textures/effects/flash.png");
   private static float currentShakeIntensity = 0.0F;
   private static int shakeDurationTicks = 0;
   private static float currentPushIntensity = 0.0F;
   private static float lastYawOffset = 0.0F;
   private static float lastPitchOffset = 0.0F;
   private static final Random random = new Random();
   private static final List<PhysicsBasedExplosionEffect> activeExplosions = new ArrayList<>();
   private static final List<ClientEffects.TrackedSound> activeTrackedSounds = new ArrayList<>();
   private static final List<ShockwaveEffect> activeShockwaves = new ArrayList<>();
   private static final List<GroundDustEffect> activeDustClouds = new ArrayList<>();
   private static final List<GroundMistEffect> activeMistClouds = new ArrayList<>();
   private static final List<ClientEffects.FlashEffect> activeFlashEffects = new ArrayList<>();
   private static final List<ClientEffects.PendingShake> pendingShakes = new ArrayList<>();

   public static void addTrackedSound(PlayTrackedSoundPacket msg) {
      SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getValue(msg.getSoundId());
      if (sound != null) {
         activeTrackedSounds.add(
            new ClientEffects.TrackedSound(msg.getExplosionPos(), sound, msg.getVolume(), msg.getPitch(), msg.getDelayTicks(), msg.isPlayerInHouse())
         );
      }
   }

   private static Vec3 calculateSoundPosition(Player player, Vec3 explosionPos, boolean isPlayerInHouse) {
      Vec3 playerPos = player.getEyePosition();
      Vec3 startPos = isPlayerInHouse ? explosionPos : playerPos;
      Vec3 endPos = isPlayerInHouse ? playerPos : explosionPos;
      ClipContext context = new ClipContext(startPos, endPos, Block.COLLIDER, Fluid.NONE, player);
      BlockHitResult hitResult = player.level().clip(context);
      if (hitResult.getType() == Type.MISS) {
         Vec3 direction = explosionPos.subtract(playerPos).normalize();
         if (direction.lengthSqr() < 0.001) {
            direction = player.getLookAngle();
         }
         return playerPos.add(direction.scale(45.0));
      } else {
         Vec3 hitPos = hitResult.getLocation();
         Vec3 rayDir = endPos.subtract(startPos).normalize();
         return hitPos.subtract(rayDir.scale(0.1));
      }
   }

   private static void handleTrackedSoundsTick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && mc.getSoundManager() != null) {
         Iterator<ClientEffects.TrackedSound> iterator = activeTrackedSounds.iterator();
         while (iterator.hasNext()) {
            ClientEffects.TrackedSound tracked = iterator.next();
            if (tracked.isFinished()) {
               iterator.remove();
            } else {
               tracked.tick(mc.player, mc.getSoundManager(), mc.player.getRandom());
            }
         }
      }
   }

   public static void triggerLocalCameraShake(float intensity, int durationTicks, float pushIntensity) {
      if (Config.CLIENT.enableCameraShake.get()) {
         float amplifiedIntensity = intensity * (Config.CLIENT.cameraShakeAmplifier.get().floatValue() * 10.0F);
         float amplifiedPush = 0.0F;
         if (Config.COMMON.enablePlayerShake.get()) {
            amplifiedPush = pushIntensity * (Config.COMMON.playerShakeAmplifier.get().floatValue() * 5.0F);
         }

         if (amplifiedIntensity > currentShakeIntensity || shakeDurationTicks == 0 || durationTicks > shakeDurationTicks) {
            currentShakeIntensity = amplifiedIntensity;
            shakeDurationTicks = durationTicks;
            currentPushIntensity = amplifiedPush;
         }
      }
   }

   public static void triggerDelayedCameraShake(float intensity, int durationTicks, float pushIntensity, int delayTicks) {
      if (Config.CLIENT.enableCameraShake.get()) {
         if (delayTicks <= 0) {
            triggerLocalCameraShake(intensity, durationTicks, pushIntensity);
         } else {
            pendingShakes.add(new ClientEffects.PendingShake(delayTicks, intensity, durationTicks, pushIntensity));
         }
      }
   }

   public static void triggerRealisticExplosion(Vec3 position, float power) {
      activeExplosions.add(new PhysicsBasedExplosionEffect(position, power));
   }

   public static void addFlashEffect(Vec3 explosionPos, float power) {
      activeFlashEffects.add(new ClientEffects.FlashEffect(explosionPos, power));
   }

   public static void onClientTick() {
      if (!Minecraft.getInstance().isPaused()) {
         Blur.onClientTick();
         CameraShakeConcussionEffect.onClientTick();
         ExplosionWindController.tick();
         handleCameraShakeTick();
         handlePendingShakesTick();
         handleTrackedSoundsTick();
         activeExplosions.removeIf(effect -> {
            effect.tick();
            return effect.isFinished();
         });
         activeShockwaves.removeIf(effect -> {
            effect.tick();
            return effect.isFinished();
         });
         activeDustClouds.removeIf(effect -> {
            effect.tick();
            return effect.isFinished();
         });
         activeMistClouds.removeIf(effect -> {
            effect.tick();
            return effect.isFinished();
         });
         activeFlashEffects.removeIf(ClientEffects.FlashEffect::isFinished);
      }
   }

   public static void renderFlash(GuiGraphicsExtractor guiGraphics) {
      if (!Config.CLIENT.enableFlashEffect.get()) {
         return;
      }
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !activeFlashEffects.isEmpty()) {
         float maxOpacity = 0.0F;
         for (ClientEffects.FlashEffect effect : activeFlashEffects) {
            float opacity = effect.getCurrentOpacity(mc.player);
            if (opacity > maxOpacity) {
               maxOpacity = opacity;
            }
         }

         if (maxOpacity > 0.0F) {
            int screenWidth = guiGraphics.guiWidth();
            int screenHeight = guiGraphics.guiHeight();
            int color = ARGB.white(Mth.clamp(maxOpacity, 0.0F, 1.0F));
            guiGraphics.blit(RenderPipelines.GUI_TEXTURED, FLASH_TEXTURE, 0, 0, 0.0F, 0.0F, screenWidth, screenHeight, screenWidth, screenHeight, color);
         }
      }
   }

   private static void handlePendingShakesTick() {
      if (!pendingShakes.isEmpty()) {
         Iterator<ClientEffects.PendingShake> it = pendingShakes.iterator();
         while (it.hasNext()) {
            ClientEffects.PendingShake ps = it.next();
            ps.delayTicks--;
            if (ps.delayTicks <= 0) {
               triggerLocalCameraShake(ps.intensity, ps.durationTicks, ps.pushIntensity);
               it.remove();
            }
         }
      }
   }

   public static void triggerShockwave(Vec3 position, float power) {
      activeShockwaves.add(new ShockwaveEffect(position, power));
   }

   public static void triggerDustCloud(Vec3 position, float power) {
      if (Config.CLIENT.enableGroundDustEffect.get()) {
         activeDustClouds.add(new GroundDustEffect(position, power));
      }
   }

   public static void triggerMistCloud(Vec3 position, float power) {
      if (Config.CLIENT.enableGroundMistEffect.get()) {
         activeMistClouds.add(new GroundMistEffect(position, power));
      }
   }

   public static void triggerAmbientCaveDust(float power) {
      Minecraft mc = Minecraft.getInstance();
      LocalPlayer player = mc.player;
      ClientLevel level = mc.level;
      if (player != null && level != null) {
         int particleCount = Mth.clamp(15 + (int)(power / 10.0F * 3.5), 10, 70);
         BlockPos playerPos = player.blockPosition();
         BlockState ceilingState = Blocks.STONE.defaultBlockState();

         for (int i = 3; i < 10; i++) {
            BlockState state = level.getBlockState(playerPos.above(i));
            if (!state.isAir()) {
               ceilingState = state;
               break;
            }
         }

         for (int i = 0; i < particleCount; i++) {
            double x = player.getX() + (random.nextDouble() - 0.5) * 16.0;
            double z = player.getZ() + (random.nextDouble() - 0.5) * 16.0;
            double y = player.getY() + 4.0 + random.nextDouble() * 6.0;
            level.addParticle(new BlockParticleOption(ParticleTypes.FALLING_DUST, ceilingState), x, y, z, 0.0, -0.15, 0.0);
         }
      }
   }

   private static void handleCameraShakeTick() {
      Minecraft mc = Minecraft.getInstance();
      Player player = mc.player;
      if (player != null) {
         player.turn(-lastYawOffset, -lastPitchOffset);
         lastYawOffset = 0.0F;
         lastPitchOffset = 0.0F;
         if (shakeDurationTicks > 0) {
            float progress = shakeDurationTicks / 30.0F;
            float cameraIntensity = currentShakeIntensity * Mth.sin(progress * (float)Math.PI);
            float yawChange = (random.nextFloat() - 0.5F) * 2.0F * cameraIntensity;
            float pitchChange = (random.nextFloat() - 0.5F) * 1.0F * cameraIntensity;
            player.turn(yawChange, pitchChange);
            lastYawOffset = yawChange;
            lastPitchOffset = pitchChange;
            if (currentPushIntensity > 0.0F) {
               float pushFactor = currentPushIntensity * Mth.sin(progress * (float)Math.PI) * 0.1F;
               player.push((random.nextDouble() - 0.5) * pushFactor, 0.0, (random.nextDouble() - 0.5) * pushFactor);
            }
            shakeDurationTicks--;
         } else {
            currentShakeIntensity = 0.0F;
            currentPushIntensity = 0.0F;
         }
      } else if (shakeDurationTicks > 0 || lastYawOffset != 0.0F || lastPitchOffset != 0.0F) {
         lastYawOffset = 0.0F;
         lastPitchOffset = 0.0F;
         shakeDurationTicks = 0;
         currentShakeIntensity = 0.0F;
         currentPushIntensity = 0.0F;
      }
   }

   public static void triggerLineSparks(Vec3 position, float power) {
      if (Config.CLIENT.enableLineSparks.get()) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            double amountMultiplier = Config.CLIENT.lineSparkAmountMultiplier.get();
            if (!(amountMultiplier <= 0.0)) {
               int sparkCount = Mth.clamp((int)(power * 15.0F * amountMultiplier), 15, 500);
               for (int i = 0; i < sparkCount; i++) {
                  Vec3 motion = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5).normalize();
                  float powerFraction = power / 100.0F;
                  float force = random.nextFloat() < 0.25F
                     ? Mth.lerp(powerFraction, 0.5F, 8.0F) * (0.9F + random.nextFloat() * 0.4F)
                     : Mth.lerp(powerFraction, 0.3F, 4.5F) * (0.7F + random.nextFloat() * 0.4F);
                  motion = motion.scale(force);
                  level.addParticle(ModParticles.LINE_SPARK.get(), position.x, position.y, position.z, motion.x, motion.y, motion.z);
               }
            }
         }
      }
   }

   private static class FlashEffect {
      final Vec3 explosionPos;
      final float power;
      final long startTime;
      final float maxDurationTicks;
      final float maxOpacity;
      final float maxDistance;

      FlashEffect(Vec3 explosionPos, float power) {
         this.explosionPos = explosionPos;
         this.power = power;
         this.startTime = System.currentTimeMillis();
         this.maxDurationTicks = this.calculateDuration(power) * 20.0F;
         this.maxOpacity = this.calculateMaxOpacity(power);
         this.maxDistance = this.calculateMaxDistance(power);
      }

      private float calculateDuration(float power) {
         if (power <= 1.0F) {
            return 0.5F;
         } else if (power <= 5.0F) {
            return 1.0F;
         } else if (power <= 10.0F) {
            return 2.5F;
         } else {
            return power <= 25.0F ? 3.5F : 5.5F;
         }
      }

      private float calculateMaxDistance(float power) {
         if (power <= 1.0F) {
            return 30.0F;
         } else if (power <= 5.0F) {
            return 30.0F + (power - 1.0F) * 70.0F / 4.0F;
         } else if (power <= 10.0F) {
            return 100.0F + (power - 5.0F) * 100.0F / 5.0F;
         } else if (power <= 25.0F) {
            return 200.0F + (power - 10.0F) * 200.0F / 15.0F;
         } else {
            return power <= 40.0F ? 400.0F + (power - 25.0F) * 300.0F / 15.0F : 700.0F + (power - 40.0F) * 50.0F;
         }
      }

      private float calculateMaxOpacity(float power) {
         float baseOpacity;
         if (power <= 1.0F) {
            baseOpacity = 0.5F;
         } else if (power <= 5.0F) {
            baseOpacity = 0.7F;
         } else if (power <= 10.0F) {
            baseOpacity = 0.9F;
         } else {
            baseOpacity = 1.0F;
         }
         return baseOpacity * Config.CLIENT.flashMaxOpacity.get().floatValue();
      }

      public float getCurrentOpacity(Player player) {
         long elapsed = System.currentTimeMillis() - this.startTime;
         float elapsedTicks = (float)elapsed / 50.0F;
         if (elapsedTicks > this.maxDurationTicks) {
            return 0.0F;
         }
         float progress = elapsedTicks / this.maxDurationTicks;
         float fadeOpacity = this.maxOpacity * (1.0F - progress * progress);
         double distance = player.getEyePosition().distanceTo(this.explosionPos);
         float distanceFactor = Math.max(0.0F, 1.0F - (float)distance / this.maxDistance);
         Vec3 viewVec = player.getLookAngle();
         Vec3 dirToExplosion = this.explosionPos.subtract(player.getEyePosition()).normalize();
         float dot = (float)viewVec.dot(dirToExplosion);
         float angleFactor = Math.max(0.0F, dot);
         return !this.isVisible(player, this.explosionPos) ? 0.0F : fadeOpacity * distanceFactor * angleFactor;
      }

      private boolean isVisible(Player player, Vec3 explosionPos) {
         Vec3 start = player.getEyePosition();
         ClipContext context = new ClipContext(start, explosionPos, Block.VISUAL, Fluid.NONE, player);
         BlockHitResult hit = player.level().clip(context);
         if (hit.getType() == Type.MISS) {
            return true;
         }
         if (this.power > 10.0F) {
            int numChecks = Math.max(1, (int)(this.power / 10.0F));
            for (int i = 1; i <= numChecks; i++) {
               Vec3 elevatedStart = start.add(0.0, 5.0 * i, 0.0);
               Vec3 elevatedEnd = explosionPos.add(0.0, 5.0 * i, 0.0);
               ClipContext elevatedContext = new ClipContext(elevatedStart, elevatedEnd, Block.VISUAL, Fluid.NONE, player);
               if (player.level().clip(elevatedContext).getType() == Type.MISS) {
                  return true;
               }
            }
         }
         return false;
      }

      public boolean isFinished() {
         return (float)(System.currentTimeMillis() - this.startTime) / 50.0F > this.maxDurationTicks;
      }
   }

   private static class PendingShake {
      int delayTicks;
      final float intensity;
      final int durationTicks;
      final float pushIntensity;

      PendingShake(int delayTicks, float intensity, int durationTicks, float pushIntensity) {
         this.delayTicks = delayTicks;
         this.intensity = intensity;
         this.durationTicks = durationTicks;
         this.pushIntensity = pushIntensity;
      }
   }

   private static class TrackedSound {
      final Vec3 explosionPos;
      final SoundEvent sound;
      final float volume;
      final float pitch;
      long delayTicks;
      PositionalSoundInstance soundInstance;
      boolean started = false;
      private int updateCooldown = 0;
      private final boolean isPlayerInHouse;

      TrackedSound(Vec3 explosionPos, SoundEvent sound, float volume, float pitch, long delayTicks, boolean isPlayerInHouse) {
         this.explosionPos = explosionPos;
         this.sound = sound;
         this.volume = volume;
         this.pitch = pitch;
         this.delayTicks = delayTicks;
         this.isPlayerInHouse = isPlayerInHouse;
      }

      public void tick(Player player, SoundManager soundManager, RandomSource random) {
         if (this.soundInstance == null || !this.soundInstance.isStopped()) {
            if (!this.started) {
               this.delayTicks--;
               if (this.delayTicks <= 0L) {
                  Vec3 soundPos = ClientEffects.calculateSoundPosition(player, this.explosionPos, this.isPlayerInHouse);
                  this.soundInstance = new PositionalSoundInstance(
                     this.sound, SoundSource.BLOCKS, this.volume, this.pitch, random, soundPos.x, soundPos.y, soundPos.z
                  );
                  soundManager.play(this.soundInstance);
                  this.started = true;
               }
            } else {
               this.updateCooldown--;
               if (this.updateCooldown <= 0) {
                  this.updateCooldown = 10;
                  Vec3 newSoundPos = ClientEffects.calculateSoundPosition(player, this.explosionPos, this.isPlayerInHouse);
                  this.soundInstance.updatePosition(newSoundPos);
               }
            }
         }
      }

      public boolean isFinished() {
         return this.soundInstance != null && this.soundInstance.isStopped();
      }
   }
}
