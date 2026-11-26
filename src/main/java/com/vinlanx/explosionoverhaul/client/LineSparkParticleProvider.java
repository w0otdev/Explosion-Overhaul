package com.vinlanx.explosionoverhaul.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.RandomSource;

public class LineSparkParticleProvider implements ParticleProvider<SimpleParticleType> {
   private final SpriteSet spriteSet;

   public LineSparkParticleProvider(SpriteSet spriteSet) {
      this.spriteSet = spriteSet;
   }

   @Override
   public Particle createParticle(
      SimpleParticleType type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd, RandomSource random
   ) {
      return new LineSparkParticle(level, x, y, z, xd, yd, zd, this.spriteSet);
   }
}
