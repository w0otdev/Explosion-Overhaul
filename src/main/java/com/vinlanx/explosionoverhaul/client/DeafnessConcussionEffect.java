package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.Config;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;

public class DeafnessConcussionEffect {
   public static int DELAY_TICKS = 3;
   public static int FADE_TO_SILENT_TICKS = 5;
   public static int FADE_FROM_SILENT_TICKS = 100;
   private static DeafnessConcussionEffect.Phase phase = DeafnessConcussionEffect.Phase.NONE;
   private static int ticksInPhase = 0;
   private static int phaseTicksTotal = 0;
   private static int silentTicks = 0;
   private static double baseMasterVolume = 1.0;
   private static float currentIntensity = 0.0F;
   private static float lastIntensity = 0.0F;
   public static boolean debugShowChat = false;
   public static volatile boolean enabled = true;

   public static void register() {
   }

   public static boolean start(float intensity, double silentSeconds, double effectivePercent, String visibility, int intensityPercent) {
      if (!enabled) {
         return false;
      }

      float effectiveIntensity = Config.CLIENT.enableDeafness.get() ? intensity : 0.001F;
      if (effectiveIntensity < 1.0E-4F) {
         return false;
      }

      Minecraft mc = Minecraft.getInstance();
      if (mc != null && mc.level != null && mc.player != null) {
         Options options = mc.options;
         if (options == null) {
            return false;
         }

         baseMasterVolume = options.getSoundSourceOptionInstance(SoundSource.MASTER).get();
         if (phase != DeafnessConcussionEffect.Phase.NONE) {
            currentIntensity = Math.min(1.0F, currentIntensity + effectiveIntensity);
            silentTicks = Math.min(2000, silentTicks + (int)Math.round(silentSeconds * 20.0));
            if (phase != DeafnessConcussionEffect.Phase.SILENT) {
               phase = DeafnessConcussionEffect.Phase.FADE_IN;
               ticksInPhase = 0;
               phaseTicksTotal = FADE_TO_SILENT_TICKS;
            }
         } else {
            currentIntensity = effectiveIntensity;
            silentTicks = Math.max(0, (int)Math.round(silentSeconds * 20.0));
            phase = DeafnessConcussionEffect.Phase.DELAY;
            ticksInPhase = 0;
            phaseTicksTotal = DELAY_TICKS;
         }

         lastIntensity = currentIntensity;
         if (debugShowChat) {
            LocalPlayer player = mc.player;
            if (player != null) {
               String msg = String.format(
                  "Concussion %.1f%% (%s) — Deafness %d%%, %.1fs",
                  effectivePercent, visibility, intensityPercent, silentSeconds
               );
               player.sendSystemMessage(Component.literal(msg).withStyle(ChatFormatting.WHITE));
            }
         }
         return true;
      }
      return false;
   }

   public static void onClientTick() {
      if (phase != DeafnessConcussionEffect.Phase.NONE) {
         Minecraft mc = Minecraft.getInstance();
         if (mc == null || mc.options == null) {
            resetVolume();
         } else if (!mc.isPaused()) {
            ticksInPhase++;
            double t = Math.min(1.0, (double)ticksInPhase / Math.max(1, phaseTicksTotal));
            switch (phase) {
               case DELAY -> {
                  if (ticksInPhase >= phaseTicksTotal) {
                     nextPhase(DeafnessConcussionEffect.Phase.FADE_IN, FADE_TO_SILENT_TICKS);
                  }
               }
               case FADE_IN -> {
                  double minGain = baseMasterVolume * (1.0 - currentIntensity);
                  double gain = lerp(baseMasterVolume, minGain, easeOutQuad(t));
                  applyMasterVolume(gain);
                  if (ticksInPhase >= phaseTicksTotal) {
                     nextPhase(DeafnessConcussionEffect.Phase.SILENT, silentTicks);
                  }
               }
               case SILENT -> {
                  double minGain = baseMasterVolume * (1.0 - currentIntensity);
                  applyMasterVolume(minGain);
                  if (ticksInPhase >= phaseTicksTotal) {
                     nextPhase(DeafnessConcussionEffect.Phase.FADE_OUT, FADE_FROM_SILENT_TICKS);
                  }
               }
               case FADE_OUT -> {
                  double minGain = baseMasterVolume * (1.0 - currentIntensity);
                  double gain = lerp(minGain, baseMasterVolume, easeInOutQuad(t));
                  applyMasterVolume(gain);
                  if (ticksInPhase >= phaseTicksTotal) {
                     stop();
                  }
               }
               default -> {}
            }
         }
      }
   }

   private static void nextPhase(DeafnessConcussionEffect.Phase next, int durationTicks) {
      phase = next;
      ticksInPhase = 0;
      phaseTicksTotal = durationTicks;
   }

   public static void stop() {
      resetVolume();
      phase = DeafnessConcussionEffect.Phase.NONE;
      ticksInPhase = 0;
      phaseTicksTotal = 0;
      lastIntensity = 0.0F;
   }

   public static boolean isActive() {
      return phase != DeafnessConcussionEffect.Phase.NONE;
   }

   private static void resetVolume() {
      LowPassConcussionEffect.setDeafnessGain(1.0F);
   }

   private static void applyMasterVolume(double volume) {
      float clamped = (float)Math.max(0.0, Math.min(1.0, volume));
      LowPassConcussionEffect.setDeafnessGain(clamped);
   }

   private static double lerp(double a, double b, double t) {
      return a + (b - a) * t;
   }

   private static double easeOutQuad(double t) {
      return 1.0 - (1.0 - t) * (1.0 - t);
   }

   private static double easeInOutQuad(double t) {
      return t < 0.5 ? 2.0 * t * t : 1.0 - Math.pow(-2.0 * t + 2.0, 2.0) / 2.0;
   }

   private enum Phase {
      NONE,
      DELAY,
      FADE_IN,
      SILENT,
      FADE_OUT;
   }
}
