package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.SmokeParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class SmokeParticle extends SingleQuadParticle {
   private final float initialAlpha;
   private final boolean isHeavy;
   private final float windSpeed;

   protected SmokeParticle(
      ClientLevel pLevel, double pX, double pY, double pZ, double pXSpeed, double pYSpeed, double pZSpeed, SmokeParticleOptions options, SpriteSet spriteSet
   ) {
      super(pLevel, pX, pY, pZ, pXSpeed, pYSpeed, pZSpeed, spriteSet.get(pLevel.getRandom()));
      this.friction = 0.96F;
      this.gravity = 0.0F;
      this.lifetime = options.getLifetime();
      this.quadSize = options.getScale();
      this.rCol = options.getRed();
      this.gCol = options.getGreen();
      this.bCol = options.getBlue();
      this.alpha = options.getAlpha();
      this.initialAlpha = options.getAlpha();
      this.isHeavy = options.isHeavy();
      this.windSpeed = options.getWindSpeed();
   }

   @Override
   public void tick() {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      if (this.age++ >= this.lifetime) {
         this.remove();
      } else {
         if (this.isHeavy) {
            this.yd = -0.04;
         }

         this.move(this.xd, this.yd, this.zd);
         this.xd *= this.friction;
         this.yd *= this.friction;
         this.zd *= this.friction;

         if (this.windSpeed > 0.0F) {
            Vec3 direction = ExplosionWindController.getWindDirection();
            if (direction != Vec3.ZERO) {
               double targetX = direction.x * this.windSpeed;
               double targetZ = direction.z * this.windSpeed;
               this.xd += (targetX - this.xd) * 0.12;
               this.zd += (targetZ - this.zd) * 0.12;
            }
         }

         float lifeProgress = (float)this.age / Math.max(1, this.lifetime);
         this.alpha = this.initialAlpha * (1.0F - lifeProgress);
      }
   }

   @Override
   protected SingleQuadParticle.Layer getLayer() {
      return SingleQuadParticle.Layer.TRANSLUCENT;
   }

   public static class Provider implements ParticleProvider<SmokeParticleOptions> {
      private final SpriteSet sprites;

      public Provider(SpriteSet sprites) {
         this.sprites = sprites;
      }

      @Override
      public Particle createParticle(
         SmokeParticleOptions options, ClientLevel level, double x, double y, double z, double xd, double yd, double zd, RandomSource random
      ) {
         return new SmokeParticle(level, x, y, z, xd, yd, zd, options, this.sprites);
      }
   }
}
