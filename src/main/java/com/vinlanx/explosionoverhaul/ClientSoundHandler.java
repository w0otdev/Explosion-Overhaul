package com.vinlanx.explosionoverhaul;

public class ClientSoundHandler {
   private static boolean suppressVanillaExplosionSound = false;
   private static int suppressionTicksRemaining = 0;

   public static void register() {
   }

   public static void setSuppressVanillaExplosionSound(boolean suppress, int durationTicks) {
      suppressVanillaExplosionSound = suppress;
      suppressionTicksRemaining = durationTicks;
   }

   public static void onClientTick() {
      if (suppressionTicksRemaining > 0) {
         suppressionTicksRemaining--;
      } else if (suppressionTicksRemaining == 0 && suppressVanillaExplosionSound) {
         suppressVanillaExplosionSound = false;
      }
   }

   public static boolean shouldSuppressVanillaExplosionSound() {
      return suppressVanillaExplosionSound;
   }
}
