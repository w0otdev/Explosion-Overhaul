package com.vinlanx.explosionoverhaul.mixin;

import com.vinlanx.explosionoverhaul.client.SoundPhysicsCompatibility;
import org.lwjgl.openal.AL10;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "com.sonicether.soundphysics.SoundPhysics", remap = false)
public abstract class SoundPhysicsEnvironmentMixin {
   @Inject(method = "setEnvironment", at = @At("HEAD"), remap = false)
   private static void onSetEnvironment(
      int sourceID, float sg0, float sg1, float sg2, float sg3, float sc0, float sc1, float sc2, float sc3, float dc, float dg, CallbackInfo ci
   ) {
      SoundPhysicsCompatibility.cacheParams(sourceID, sg0, sg1, sg2, sg3, sc0, sc1, sc2, sc3, dc, dg);
   }

   @ModifyVariable(method = "setEnvironment", at = @At("HEAD"), remap = false, ordinal = 0, argsOnly = true)
   private static float modifySendGain0(float value, int sourceID) {
      return isRelative(sourceID) ? value : SoundPhysicsCompatibility.combineGain(value);
   }

   @ModifyVariable(method = "setEnvironment", at = @At("HEAD"), remap = false, ordinal = 1, argsOnly = true)
   private static float modifySendGain1(float value, int sourceID) {
      return isRelative(sourceID) ? value : SoundPhysicsCompatibility.combineGain(value);
   }

   @ModifyVariable(method = "setEnvironment", at = @At("HEAD"), remap = false, ordinal = 2, argsOnly = true)
   private static float modifySendGain2(float value, int sourceID) {
      return isRelative(sourceID) ? value : SoundPhysicsCompatibility.combineGain(value);
   }

   @ModifyVariable(method = "setEnvironment", at = @At("HEAD"), remap = false, ordinal = 3, argsOnly = true)
   private static float modifySendGain3(float value, int sourceID) {
      return isRelative(sourceID) ? value : SoundPhysicsCompatibility.combineGain(value);
   }

   @ModifyVariable(method = "setEnvironment", at = @At("HEAD"), remap = false, ordinal = 4, argsOnly = true)
   private static float modifySendCutoff0(float value, int sourceID) {
      return isRelative(sourceID) ? value : SoundPhysicsCompatibility.combineHF(value);
   }

   @ModifyVariable(method = "setEnvironment", at = @At("HEAD"), remap = false, ordinal = 5, argsOnly = true)
   private static float modifySendCutoff1(float value, int sourceID) {
      return isRelative(sourceID) ? value : SoundPhysicsCompatibility.combineHF(value);
   }

   @ModifyVariable(method = "setEnvironment", at = @At("HEAD"), remap = false, ordinal = 6, argsOnly = true)
   private static float modifySendCutoff2(float value, int sourceID) {
      return isRelative(sourceID) ? value : SoundPhysicsCompatibility.combineHF(value);
   }

   @ModifyVariable(method = "setEnvironment", at = @At("HEAD"), remap = false, ordinal = 7, argsOnly = true)
   private static float modifySendCutoff3(float value, int sourceID) {
      return isRelative(sourceID) ? value : SoundPhysicsCompatibility.combineHF(value);
   }

   @ModifyVariable(method = "setEnvironment", at = @At("HEAD"), remap = false, ordinal = 8, argsOnly = true)
   private static float modifyDirectCutoff(float value, int sourceID) {
      return isRelative(sourceID) ? value : SoundPhysicsCompatibility.combineHF(value);
   }

   @ModifyVariable(method = "setEnvironment", at = @At("HEAD"), remap = false, ordinal = 9, argsOnly = true)
   private static float modifyDirectGain(float value, int sourceID) {
      return isRelative(sourceID) ? value : SoundPhysicsCompatibility.combineGain(value);
   }

   private static boolean isRelative(int sourceID) {
      try {
         return AL10.alGetSourcei(sourceID, 514) == 1;
      } catch (Throwable ignored) {
         return false;
      }
   }
}
