package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.CustomGlowParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.RandomSource;

public class CustomGlowParticleProvider implements ParticleProvider<CustomGlowParticleOptions> {
   private final SpriteSet sprites;

   public CustomGlowParticleProvider(SpriteSet sprites) {
      this.sprites = sprites;
   }

   @Override
   public Particle createParticle(
      CustomGlowParticleOptions options, ClientLevel level, double x, double y, double z, double xd, double yd, double zd, RandomSource random
   ) {
      return new CustomGlowParticle(level, x, y, z, xd, yd, zd, options, this.sprites);
   }
}
