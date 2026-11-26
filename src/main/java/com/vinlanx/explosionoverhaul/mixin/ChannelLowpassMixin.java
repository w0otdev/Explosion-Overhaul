package com.vinlanx.explosionoverhaul.mixin;

import com.mojang.blaze3d.audio.Channel;
import com.vinlanx.explosionoverhaul.client.LowPassConcussionEffect;
import com.vinlanx.explosionoverhaul.client.SoundEngineAudioQueue;
import com.vinlanx.explosionoverhaul.client.SoundPhysicsCompatibility;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Channel.class)
public class ChannelLowpassMixin {
   @Shadow
   @Final
   private int source;

   @Inject(method = "play()V", at = @At("HEAD"))
   private void onPlay(CallbackInfo ci) {
      try {
         boolean active = LowPassConcussionEffect.isActive();
         if ("Sound engine".equals(Thread.currentThread().getName())) {
            SoundEngineAudioQueue.drainNow();
         }

         if (active) {
            SoundEngineAudioQueue.enqueueAudio(() -> LowPassConcussionEffect.attachFilterToSource(this.source));
            if ("Sound engine".equals(Thread.currentThread().getName())) {
               SoundEngineAudioQueue.drainNow();
            }
         }
      } catch (Throwable ignored) {
      }
   }

   @Inject(method = "stop()V", at = @At("HEAD"))
   private void onStop(CallbackInfo ci) {
      if (SoundPhysicsCompatibility.isCompatibilityEnabled()) {
         SoundPhysicsCompatibility.onSourceStop(this.source);
      }

      try {
         SoundEngineAudioQueue.enqueueAudio(() -> LowPassConcussionEffect.detachFilterFromSource(this.source));
         if ("Sound engine".equals(Thread.currentThread().getName())) {
            SoundEngineAudioQueue.drainNow();
         }
      } catch (Throwable ignored) {
      }
   }
}
