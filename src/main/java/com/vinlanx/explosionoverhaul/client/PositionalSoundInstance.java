package com.vinlanx.explosionoverhaul.client;

import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance.Attenuation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class PositionalSoundInstance extends AbstractTickableSoundInstance {
   public PositionalSoundInstance(SoundEvent pSound, SoundSource pSource, float pVolume, float pPitch, RandomSource pRandom, double pX, double pY, double pZ) {
      super(pSound, pSource, pRandom);
      this.volume = pVolume;
      this.pitch = pPitch;
      this.x = pX;
      this.y = pY;
      this.z = pZ;
      this.looping = false;
      this.delay = 0;
      this.relative = false;
      this.attenuation = Attenuation.LINEAR;
   }

   @Override
   public void tick() {
   }

   public void updatePosition(Vec3 newPosition) {
      this.x = newPosition.x();
      this.y = newPosition.y();
      this.z = newPosition.z();
   }
}
