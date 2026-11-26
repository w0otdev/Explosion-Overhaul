package com.vinlanx.explosionoverhaul.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

public class CameraShakeConcussionEffect {
   private static final int FADE_IN_TICKS = 40;
   private static final int FADE_OUT_TICKS = 40;
   private static CameraShakeConcussionEffect.Phase phase = CameraShakeConcussionEffect.Phase.IDLE;
   private static int ticksInPhase = 0;
   private static int holdTicks = 0;
   private static float currentIntensity = 0.0F;
   private static float targetIntensity = 0.0F;
   private static float lastYawOffset = 0.0F;
   private static float lastPitchOffset = 0.0F;

   public static boolean isActive() {
      return phase != CameraShakeConcussionEffect.Phase.IDLE;
   }

   public static void start(int seconds, float intensity) {
      int newHoldTicks = Mth.clamp(seconds, 1, 100) * 20;
      float newIntensity = Math.max(0.0F, intensity);
      if (phase != CameraShakeConcussionEffect.Phase.IDLE) {
         targetIntensity += newIntensity;
         holdTicks = Math.min(2000, holdTicks + newHoldTicks);
         if (phase == CameraShakeConcussionEffect.Phase.FADE_OUT) {
            phase = CameraShakeConcussionEffect.Phase.HOLD;
            ticksInPhase = 0;
         }
      } else {
         targetIntensity = newIntensity;
         holdTicks = newHoldTicks;
         ticksInPhase = 0;
         phase = CameraShakeConcussionEffect.Phase.FADE_IN;
         currentIntensity = 0.0F;
      }
   }

   public static void onClientTick() {
      Minecraft mc = Minecraft.getInstance();
      if (!mc.isPaused()) {
         LocalPlayer player = mc.player;
         if (player == null) {
            stop();
         } else {
            player.turn(-lastYawOffset, -lastPitchOffset);
            lastYawOffset = 0.0F;
            lastPitchOffset = 0.0F;
            if (phase != CameraShakeConcussionEffect.Phase.IDLE) {
               ticksInPhase++;
               switch (phase) {
                  case FADE_IN -> {
                     float tx = ticksInPhase / 40.0F;
                     currentIntensity = easeInOutCubic(tx) * targetIntensity;
                     if (ticksInPhase >= 40) {
                        phase = CameraShakeConcussionEffect.Phase.HOLD;
                        ticksInPhase = 0;
                     }
                  }
                  case HOLD -> {
                     currentIntensity = targetIntensity;
                     if (ticksInPhase >= holdTicks) {
                        phase = CameraShakeConcussionEffect.Phase.FADE_OUT;
                        ticksInPhase = 0;
                     }
                  }
                  case FADE_OUT -> {
                     float t = ticksInPhase / 40.0F;
                     currentIntensity = targetIntensity * easeInOutCubic(1.0F - t);
                     if (ticksInPhase >= 40) {
                        stop();
                        return;
                     }
                  }
                  default -> {}
               }

               if (currentIntensity > 0.0F) {
                  applySway(player, player.tickCount + mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
               }
            }
         }
      }
   }

   private static void applySway(LocalPlayer player, float totalTicks) {
      float horizontalSway = Mth.sin(totalTicks * 0.04F) * 1.5F + Mth.sin(totalTicks * 0.025F) * 1.0F;
      float verticalSway = Mth.cos(totalTicks * 0.035F) * 0.8F + Mth.sin(totalTicks * 0.015F) * 0.5F;
      float yawChange = horizontalSway * currentIntensity * 50.0F;
      float pitchChange = verticalSway * currentIntensity * 30.0F;
      player.turn(yawChange, pitchChange);
      lastYawOffset = yawChange;
      lastPitchOffset = pitchChange;
   }

   public static void stop() {
      phase = CameraShakeConcussionEffect.Phase.IDLE;
      ticksInPhase = 0;
      holdTicks = 0;
      currentIntensity = 0.0F;
      targetIntensity = 0.0F;
      lastYawOffset = 0.0F;
      lastPitchOffset = 0.0F;
   }

   private static float easeInOutCubic(float t) {
      return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
   }

   private enum Phase {
      IDLE,
      FADE_IN,
      HOLD,
      FADE_OUT;
   }
}
