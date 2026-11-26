package com.vinlanx.explosionoverhaul.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

public class FadingMusicInstance extends AbstractTickableSoundInstance {
   private float targetVolume = 1.0F;
   private float fadeSpeed = 0.0F;
   private boolean shouldStop = false;

   public FadingMusicInstance(SoundEvent sound, float volume, SoundSource source) {
      super(sound, source, RandomSource.create());
      this.looping = true;
      this.delay = 0;
      this.volume = volume;
      this.pitch = 1.0F;
      this.x = 0.0;
      this.y = 0.0;
      this.z = 0.0;
      this.relative = true;
      this.attenuation = Attenuation.NONE;
      this.targetVolume = volume;
   }

   @Override
   public void tick() {
      if (Math.abs(this.volume - this.targetVolume) > 0.001F) {
         if (this.fadeSpeed != 0.0F) {
            this.volume += this.fadeSpeed;
            if (this.fadeSpeed > 0.0F && this.volume >= this.targetVolume) {
               this.volume = this.targetVolume;
            } else if (this.fadeSpeed < 0.0F && this.volume <= this.targetVolume) {
               this.volume = this.targetVolume;
            }
            this.volume = Math.max(0.0F, Math.min(1.0F, this.volume));
         } else {
            this.volume = this.targetVolume;
         }
      }

      if (this.shouldStop && this.volume <= 0.001F) {
         this.stop();
      }
   }

   public void fadeTo(float targetVolume, float durationSeconds) {
      this.targetVolume = Math.max(0.0F, Math.min(1.0F, targetVolume));
      float totalTicks = durationSeconds * 20.0F;
      float volumeDifference = this.targetVolume - this.volume;
      this.fadeSpeed = volumeDifference / totalTicks;
   }

   public void fadeOutAndStop(float durationSeconds) {
      this.fadeTo(0.0F, durationSeconds);
      this.shouldStop = true;
   }

   public float getCurrentVolume() {
      return this.volume;
   }

   public boolean hasFinishedFading() {
      return this.shouldStop && this.volume <= 0.001F;
   }
}
