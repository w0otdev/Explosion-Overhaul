package com.vinlanx.explosionoverhaul.mixin;

import com.vinlanx.explosionoverhaul.ClientSoundHandler;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SoundManager.class)
public class ClientExplosionSoundMixin {
   @Inject(method = "play(Lnet/minecraft/client/resources/sounds/SoundInstance;)Lnet/minecraft/client/sounds/SoundEngine$PlayResult;", at = @At("HEAD"), cancellable = true)
   private void explosionoverhaul$suppressExplosionSound(SoundInstance soundInstance, CallbackInfoReturnable<SoundEngine.PlayResult> cir) {
      if (ClientSoundHandler.shouldSuppressVanillaExplosionSound()
         && soundInstance != null
         && SoundEvents.GENERIC_EXPLODE.value().location().equals(soundInstance.getIdentifier())) {
         cir.setReturnValue(SoundEngine.PlayResult.NOT_STARTED);
      }
   }
}
