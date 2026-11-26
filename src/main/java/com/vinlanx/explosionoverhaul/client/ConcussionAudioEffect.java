package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.Config;
import com.vinlanx.explosionoverhaul.ModSounds;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;

public class ConcussionAudioEffect {
   public static boolean debugSendDebugMessage = false;
   public static boolean TestingHudHeart = true;
   public static float currentBPM = 23.3F;
   private static double heartbeatCycleTimer = 0.0;
   private static float heartbeatVisualPulse = 0.0F;
   private static float explosionBPMMod = 0.0F;
   private static float jumpBPMMod = 0.0F;
   private static boolean wasOnGround = true;
   private static int idleTicks = 0;
   private static boolean lubTriggered = false;
   private static boolean dubTriggered = false;

   public static void register() {
   }

   public static void onClientTick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null && !mc.player.isAlive()) {
         stopAll();
      }
   }

   public static void stopAll() {
      Blur.stop();
      DeafnessConcussionEffect.stop();
      LowPassConcussionEffect.stop();
      CameraShakeConcussionEffect.stop();
   }

   public static void start(float power, double distance, boolean hasDirectLineOfSight, boolean explosionInCave) {
      if (!Config.CLIENT.enableConcussion.get()) {
         return;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc == null || mc.level == null || mc.player == null) {
         return;
      }

      double rawPercent = computePercent(power, distance, explosionInCave);
      if (explosionInCave) {
         rawPercent = Math.min(100.0, rawPercent * 1.5);
      }

      double effectivePercent = hasDirectLineOfSight ? rawPercent : applyOcclusion(rawPercent);
      double maxDistance = computeMaxDistance(power, explosionInCave);
      if (rawPercent <= 0.0) {
         LocalPlayer player = mc.player;
         if (player != null && debugSendDebugMessage) {
            double onePercentDistance = maxDistance * 0.99;
            String outMessage = String.format(
               "Out of range. Distance: %.1f m. 1%% starts at: %.1f m.", distance, onePercentDistance
            );
            player.sendSystemMessage(Component.literal(outMessage).withStyle(ChatFormatting.GRAY));
         }
         return;
      }

      double normalized = Math.max(0.0, Math.min(1.0, effectivePercent / 100.0));
      float intensity = (float)normalized;
      if (intensity < 0.01F) {
         return;
      }

      double baseSilentSeconds = computeBaseSilentSeconds(effectivePercent, explosionInCave);
      double intensityPercent = computeBaseIntensityPercent(effectivePercent);
      double multiplier = computePowerMultiplier(power);
      double finalSilentSeconds = baseSilentSeconds * multiplier * Config.CLIENT.concussionDurationMultiplier.get();

      double lowpassChance = computeLowpassPowerChance(power, explosionInCave)
         * Config.CLIENT.concussionChanceMultiplier.get()
         * Config.CLIENT.lowPassChanceMultiplier.get();
      boolean lowpassRoll = ThreadLocalRandom.current().nextDouble() <= lowpassChance;

      double chance = computePowerChance(power, explosionInCave)
         * Config.CLIENT.concussionChanceMultiplier.get()
         * Config.CLIENT.deafnessChanceMultiplier.get();
      boolean roll = ThreadLocalRandom.current().nextDouble() <= chance;
      boolean anyAudioEffectActive = roll || lowpassRoll;

      double baseBlurSeconds = computeBaseBlurSilentSeconds(effectivePercent, explosionInCave);
      double blurMultiplier = computeBlurPowerMultiplier(power);
      double finalBlurSeconds = baseBlurSeconds * blurMultiplier * Config.CLIENT.concussionDurationMultiplier.get();
      if (!lowpassRoll) {
         if (roll) {
            finalBlurSeconds = finalSilentSeconds;
         } else {
            finalBlurSeconds /= 3.0;
         }
      }

      int blurSeconds = Math.max(1, (int)Math.round(finalBlurSeconds));
      double blurIntensityPercent = computeBaseBlurIntensityPercent(effectivePercent);
      float blurIntensity = (float)(blurIntensityPercent / 100.0);
      double swayIntensityPercent = computeBaseSwayIntensityPercent(effectivePercent) * Config.CLIENT.cameraSwayIntensity.get();
      float swayIntensity = (float)(swayIntensityPercent / 100.0);

      if (rawPercent > 0.0 && blurIntensity >= 0.01F && anyAudioEffectActive) {
         float addedBPM = 0.0F;
         if (rawPercent > 80.0) {
            addedBPM = 60.0F;
         } else if (rawPercent > 60.0) {
            addedBPM = 40.0F;
         } else if (rawPercent > 30.0) {
            addedBPM = 20.0F;
         }
         explosionBPMMod = Math.min(200.0F, explosionBPMMod + addedBPM);

         try {
            Blur.start(blurSeconds, blurIntensity);
            if (Config.CLIENT.enableCameraSway.get()) {
               CameraShakeConcussionEffect.start(blurSeconds, swayIntensity);
            }
         } catch (Throwable ignored) {
         }
      }

      int lowpassSeconds = blurSeconds;
      double lowpassIntensityPercent = computeBaseLowpassIntensityPercent(effectivePercent);
      float lowpassIntensity = Math.max(0.01F, (float)(lowpassIntensityPercent / 100.0));
      String lpVisibility = hasDirectLineOfSight ? "direct" : "occluded";
      int lowpassIntensityRound = (int)Math.round(lowpassIntensityPercent);

      if (Config.CLIENT.enableLowPass.get() && rawPercent > 0.0 && lowpassIntensity >= 0.01F && (lowpassRoll || LowPassConcussionEffect.isActive())) {
         try {
            float finalLpIntensity = lowpassRoll ? lowpassIntensity : 0.0F;
            int finalLpRound = lowpassRoll ? lowpassIntensityRound : 0;
            LowPassConcussionEffect.start(lowpassSeconds, finalLpIntensity, effectivePercent, lpVisibility, finalLpRound);
         } catch (Throwable ignored) {
         }
      }

      if (roll && Config.CLIENT.enableDeafness.get()) {
         int intensityRound = (int)Math.round(intensityPercent);
         float intensityFromIntensityPercent = (float)(intensityPercent / 100.0);
         DeafnessConcussionEffect.start(
            intensityFromIntensityPercent, (float)finalSilentSeconds, effectivePercent, lpVisibility, intensityRound
         );
      }
   }

   private static double computePercent(float power, double distance, boolean explosionInCave) {
      double maxDistance = computeMaxDistance(power, explosionInCave);
      if (maxDistance <= 0.0) {
         return 0.0;
      }
      double normalized = 1.0 - Math.max(0.0, distance) / maxDistance;
      return Math.max(0.0, Math.min(1.0, normalized)) * 100.0;
   }

   private static double computeMaxDistance(float power, boolean explosionInCave) {
      double[][] points = explosionInCave
         ? new double[][]{{1.0, 5.0}, {3.0, 10.0}, {10.0, 50.0}, {25.0, 90.0}, {50.0, 150.0}, {80.0, 200.0}, {120.0, 200.0}}
         : new double[][]{{1.0, 2.0}, {3.0, 5.0}, {10.0, 30.0}, {25.0, 70.0}, {50.0, 100.0}, {80.0, 150.0}, {120.0, 200.0}};
      return samplePiecewise(power, points);
   }

   private static double applyOcclusion(double percent) {
      if (percent >= 80.0) {
         return percent / 1.2;
      } else if (percent >= 60.0) {
         return percent / 1.4;
      } else if (percent >= 40.0) {
         return percent / 1.6;
      } else if (percent >= 20.0) {
         return percent / 3.0;
      } else {
         return 0.0;
      }
   }

   private static double computeBaseSilentSeconds(double effectivePercent, boolean explosionInCave) {
      if (!explosionInCave) {
         if (effectivePercent <= 40.0) {
            return 0.0;
         } else if (effectivePercent > 80.0) {
            return 4.0 + 1.0 * ((effectivePercent - 80.0) / 20.0);
         } else if (effectivePercent > 60.0) {
            return 2.0 + 2.0 * ((effectivePercent - 60.0) / 20.0);
         } else {
            return 1.0 + 1.0 * ((effectivePercent - 40.0) / 20.0);
         }
      } else if (effectivePercent <= 20.0) {
         return 0.0;
      } else if (effectivePercent > 80.0) {
         return 7.0 + 3.0 * ((effectivePercent - 80.0) / 20.0);
      } else if (effectivePercent > 60.0) {
         return 4.0 + 1.0 * ((effectivePercent - 60.0) / 20.0);
      } else if (effectivePercent <= 40.0) {
         return 2.0 + 1.0 * ((effectivePercent - 20.0) / 20.0);
      } else {
         return 2.0 + 1.0 * ((effectivePercent - 40.0) / 20.0);
      }
   }

   private static double computeBaseIntensityPercent(double effectivePercent) {
      if (effectivePercent <= 60.0) {
         return 0.0;
      } else if (effectivePercent <= 70.0) {
         return 60.0 * ((effectivePercent - 60.0) / 10.0);
      } else if (effectivePercent <= 85.0) {
         return 60.0 + 20.0 * ((effectivePercent - 70.0) / 15.0);
      } else if (effectivePercent <= 90.0) {
         return 80.0 + 20.0 * ((effectivePercent - 85.0) / 5.0);
      } else {
         return 100.0;
      }
   }

   private static double computePowerMultiplier(double power) {
      double[][] points = new double[][]{
         {2.0, 1.0}, {5.0, 1.2}, {6.0, 1.4}, {12.0, 1.8}, {13.0, 2.0}, {22.0, 2.3}, {23.0, 2.7}, {50.0, 3.0}, {51.0, 3.2}, {80.0, 5.0}, {120.0, 7.0}
      };
      return samplePiecewise(power, points);
   }

   private static double computePowerChance(double power, boolean explosionInCave) {
      double[][] points = explosionInCave
         ? new double[][]{{1.0, 0.25}, {2.0, 0.3}, {3.0, 0.35}, {5.0, 0.4}, {6.0, 0.5}, {10.0, 0.75}, {15.0, 0.9}, {20.0, 1.0}, {120.0, 1.0}}
         : new double[][]{
            {1.0, 0.15}, {2.0, 0.15}, {3.0, 0.175}, {5.0, 0.215}, {6.0, 0.225}, {10.0, 0.225}, {11.0, 0.35},
            {25.0, 0.4}, {26.0, 0.5}, {34.0, 0.75}, {42.0, 0.9}, {50.0, 1.0}, {120.0, 1.0}
         };
      return samplePiecewise(power, points);
   }

   private static double computeBaseBlurSilentSeconds(double effectivePercent, boolean explosionInCave) {
      if (!explosionInCave) {
         if (effectivePercent <= 40.0) {
            return 0.0;
         } else if (effectivePercent > 80.0) {
            return 6.0 + 2.0 * ((effectivePercent - 80.0) / 20.0);
         } else if (effectivePercent > 60.0) {
            return 2.0 + 4.0 * ((effectivePercent - 60.0) / 20.0);
         } else {
            return 2.0 * ((effectivePercent - 40.0) / 20.0);
         }
      } else if (effectivePercent <= 20.0) {
         return 0.0;
      } else if (effectivePercent > 80.0) {
         return 12.0 + 6.0 * ((effectivePercent - 80.0) / 20.0);
      } else if (effectivePercent > 60.0) {
         return 6.0 + 2.0 * ((effectivePercent - 60.0) / 20.0);
      } else if (effectivePercent <= 40.0) {
         return 2.0 + 2.0 * Math.max(0.0, Math.min(1.0, (effectivePercent - 20.0) / 20.0));
      } else {
         return 2.0 + 2.0 * Math.max(0.0, Math.min(1.0, (effectivePercent - 40.0) / 20.0));
      }
   }

   private static double computeBaseBlurIntensityPercent(double effectivePercent) {
      if (effectivePercent < 60.0) {
         return 0.0;
      }
      return 1.0 + 49.0 * ((effectivePercent - 60.0) / 40.0);
   }

   private static double computeBaseSwayIntensityPercent(double effectivePercent) {
      if (effectivePercent < 50.0) {
         return 0.0;
      }
      return 100.0 * ((effectivePercent - 50.0) / 50.0);
   }

   private static double computeBlurPowerMultiplier(double power) {
      return computePowerMultiplier(power);
   }

   public static void renderHeartbeatHUD(GuiGraphicsExtractor ctx) {
      if (Config.CLIENT.showHeartbeatHUD.get() && Blur.isActive()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.player != null) {
            float bps = currentBPM / 60.0F;
            String text = String.format("%.2f bps (%.1f BPM)", bps, currentBPM);
            int x = ctx.guiWidth() - 10;
            int y = 10;
            int color = 0xFFFF0000;
            if (currentBPM < 30.0F) {
               color = 0xFF55FF55;
            } else if (currentBPM < 50.0F) {
               color = 0xFFFFFF55;
            }
            ctx.text(mc.font, text, x - mc.font.width(text), y, color, false);
         }
      }
   }

   public static float getCurrentHeartbeatVisual() {
      return heartbeatVisualPulse;
   }

   public static void updateHeartbeat(LocalPlayer player, float blurIntensity) {
      if (player == null) {
         return;
      }
      if (!Blur.isActive()) {
         explosionBPMMod *= 0.98F;
         jumpBPMMod *= 0.98F;
         currentBPM = currentBPM + (23.3F - currentBPM) * 0.05F;
         if (currentBPM < 24.0F && explosionBPMMod < 0.1F && jumpBPMMod < 0.1F) {
            currentBPM = 23.3F;
            explosionBPMMod = 0.0F;
            jumpBPMMod = 0.0F;
            heartbeatVisualPulse = 0.0F;
            return;
         }
      }

      float baseBPM = 23.3F;
      boolean isMoving = player.getDeltaMovement().horizontalDistanceSqr() > 0.001;
      if (isMoving) {
         if (player.isSprinting()) {
            baseBPM = player.onGround() ? 50.0F : 60.0F;
         } else {
            baseBPM = 35.0F;
         }
      }

      float healthPercent = player.getHealth() / player.getMaxHealth();
      if (healthPercent < 0.1F) {
         baseBPM += 63.3F;
      } else if (healthPercent < 0.3F) {
         baseBPM += 43.3F;
      }

      if (!player.onGround() && wasOnGround && isMoving) {
         jumpBPMMod = Math.min(13.3F, jumpBPMMod + 3.3F);
      }

      wasOnGround = player.onGround();
      jumpBPMMod *= 0.99F;
      explosionBPMMod *= 0.995F;
      if (player.fallDistance > 3.0F) {
         baseBPM += (float)Math.min(16.6, player.fallDistance * 1.6);
      }
      if (player.getAirSupply() <= 0) {
         baseBPM += 5.0F;
      }
      if (player.isCrouching()) {
         baseBPM -= 3.3F;
      }

      if (!isMoving) {
         idleTicks++;
         if (idleTicks >= 60) {
            baseBPM -= 1.6F;
            idleTicks = 0;
         }
      } else {
         idleTicks = 0;
      }

      float finalTarget = Math.max(20.0F, Math.min(130.0F, baseBPM + jumpBPMMod + explosionBPMMod));
      if (finalTarget > currentBPM) {
         float rampSpeed = !(explosionBPMMod > 5.0F) && !Blur.isActive() ? 0.15F : 0.4F;
         currentBPM = currentBPM + (finalTarget - currentBPM) * rampSpeed;
      } else {
         currentBPM = currentBPM + (finalTarget - currentBPM) * 0.04F;
      }

      double cycleSeconds = 60.0 / Math.max(5.0F, currentBPM);
      heartbeatCycleTimer += 0.05;
      if (heartbeatCycleTimer >= cycleSeconds) {
         heartbeatCycleTimer -= cycleSeconds;
         lubTriggered = false;
         dubTriggered = false;
      }

      double t = heartbeatCycleTimer;
      float pulse = 0.0F;
      double lubEnd = cycleSeconds * 0.35;
      double pause1End = cycleSeconds * 0.45;
      double dubEnd = cycleSeconds * 0.7;
      if (t < lubEnd) {
         float s = (float)Math.sin(t / lubEnd * Math.PI);
         pulse = (float)Math.pow(s, 1.2);
         if (!lubTriggered) {
            lubTriggered = true;
            if (blurIntensity >= 0.1F && Config.CLIENT.enableHeartbeatPulse.get()) {
               try {
                  Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HEART_LAB.get(), 1.0F, 100.0F));
               } catch (Throwable ignored) {
               }
            }
         }
      } else if (t > pause1End && t < dubEnd) {
         float s = (float)Math.sin((t - pause1End) / (dubEnd - pause1End) * Math.PI);
         pulse = (float)Math.pow(s, 1.2) * 0.7F;
         if (!dubTriggered) {
            dubTriggered = true;
            if (blurIntensity >= 0.1F && Config.CLIENT.enableHeartbeatPulse.get()) {
               try {
                  Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.HEART_DAB.get(), 1.0F, 100.0F));
               } catch (Throwable ignored) {
               }
            }
         }
      }

      if ((healthPercent < 0.05F || (explosionBPMMod > 80.0F && t < 2.0)) && ThreadLocalRandom.current().nextDouble() < 0.03) {
         heartbeatCycleTimer += 0.08;
      }

      float pulseScale = 0.3F + blurIntensity * 1.5F;
      heartbeatVisualPulse = pulse * pulseScale;
   }

   private static double computeBaseLowpassIntensityPercent(double effectivePercent) {
      if (effectivePercent <= 40.0) {
         return 0.0;
      } else if (effectivePercent <= 50.0) {
         return 70.0 * ((effectivePercent - 40.0) / 10.0);
      } else if (effectivePercent <= 70.0) {
         return 70.0 + 30.0 * ((effectivePercent - 50.0) / 20.0);
      } else {
         return 100.0;
      }
   }

   private static double computeLowpassPowerChance(double power, boolean explosionInCave) {
      double[][] points = explosionInCave
         ? new double[][]{{1.0, 0.5}, {2.0, 0.6}, {3.0, 0.7}, {5.0, 0.8}, {6.0, 0.95}, {120.0, 1.0}}
         : new double[][]{{1.0, 0.3}, {2.0, 0.3}, {3.0, 0.35}, {5.0, 0.43}, {6.0, 0.45}, {10.0, 0.45}, {11.0, 0.7}, {25.0, 0.8}, {26.0, 1.0}, {120.0, 1.0}};
      return samplePiecewise(power, points);
   }

   private static double samplePiecewise(double value, double[][] points) {
      double clamped = Math.max(points[0][0], Math.min(points[points.length - 1][0], value));
      for (int i = 1; i < points.length; i++) {
         double lowerX = points[i - 1][0];
         double upperX = points[i][0];
         if (clamped <= upperX) {
            double lowerY = points[i - 1][1];
            double upperY = points[i][1];
            double t = (clamped - lowerX) / (upperX - lowerX);
            return lowerY + (upperY - lowerY) * t;
         }
      }
      return points[points.length - 1][1];
   }
}
