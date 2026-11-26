package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundSource;

public class ConcussionSoundManager {
   private static FadingMusicInstance currentLowSound = null;

   public static void register() {
   }

   public static void onClientTick() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && mc.player != null) {
         if (!mc.isPaused()) {
            boolean deafness = DeafnessConcussionEffect.isActive();
            boolean lowpass = LowPassConcussionEffect.isActive();
            boolean blur = Blur.isActive();
            float targetVolume = 0.0F;
            if (blur) {
               if (deafness) {
                  targetVolume = 1.0F;
               } else if (lowpass) {
                  targetVolume = 0.4F;
               }
            }

            if (targetVolume > 0.0F) {
               if (currentLowSound == null || !mc.getSoundManager().isActive(currentLowSound)) {
                  currentLowSound = new FadingMusicInstance(ModSounds.LOW_SOUND.get(), 0.01F, SoundSource.MASTER);
                  currentLowSound.fadeTo(targetVolume, 1.0F);
                  mc.getSoundManager().play(currentLowSound);
               } else if (Math.abs(currentLowSound.getCurrentVolume() - targetVolume) > 0.01F && !currentLowSound.hasFinishedFading()) {
                  currentLowSound.fadeTo(targetVolume, 0.5F);
               }
            } else if (currentLowSound != null && mc.getSoundManager().isActive(currentLowSound) && !currentLowSound.hasFinishedFading()) {
               currentLowSound.fadeOutAndStop(1.0F);
            }
         }
      } else if (currentLowSound != null) {
         mc.getSoundManager().stop(currentLowSound);
         currentLowSound = null;
      }
   }
}
