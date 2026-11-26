package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.Config;
import com.vinlanx.explosionoverhaul.PlasmaParticleOptions;
import com.vinlanx.explosionoverhaul.SmokeParticleOptions;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

public class PlasmaParticle extends SingleQuadParticle {
   private final SpriteSet sprites;
   private final float initialQuadSize;

   protected PlasmaParticle(
      ClientLevel pLevel, double pX, double pY, double pZ, double pXSpeed, double pYSpeed, double pZSpeed, PlasmaParticleOptions options, SpriteSet pSpriteSet
   ) {
      super(pLevel, pX, pY, pZ, pXSpeed, pYSpeed, pZSpeed, pSpriteSet.get(pLevel.getRandom()));
      this.sprites = pSpriteSet;
      this.friction = 0.96F;
      this.gravity = 0.2F;
      this.xd = pXSpeed;
      this.yd = pYSpeed;
      this.zd = pZSpeed;
      float power = options.getPower();
      float powerFraction = Mth.clamp(power / 100.0F, 0.0F, 1.0F);
      this.initialQuadSize = Mth.lerp(powerFraction, 0.4F, 2.5F);
      this.quadSize = this.initialQuadSize;
      this.lifetime = 200 + this.random.nextInt(40) - 20;
      this.rCol = 0.8F;
      this.gCol = 0.8F;
      this.bCol = 0.8F;
      this.setSpriteFromAge(pSpriteSet);
   }

   @Override
   protected SingleQuadParticle.Layer getLayer() {
      return SingleQuadParticle.Layer.TRANSLUCENT;
   }

   @Override
   public int getLightCoords(float partialTick) {
      return 15728880;
   }

   @Override
   public void tick() {
      super.tick();
      this.setSpriteFromAge(this.sprites);
      if (!this.removed) {
         float lifeProgress = (float)this.age / Math.max(1, this.lifetime);
         float flicker = 1.0F - this.random.nextFloat() * 0.3F;
         this.alpha = Mth.clamp(flicker * (1.0F - lifeProgress * lifeProgress), 0.0F, 1.0F);
         this.quadSize = this.initialQuadSize * (0.9F + this.random.nextFloat() * 0.2F);
         if (Config.CLIENT.enablePlasmaSmokeTrail.get() && this.age > 2 && this.random.nextFloat() < Config.CLIENT.plasmaSmokeFrequency.get()) {
            int smokeCount = Config.CLIENT.plasmaSmokeCount.get();
            for (int i = 0; i < smokeCount; i++) {
               this.level.addParticle(
                  new SmokeParticleOptions(0.5F, 200, 0.6F, 0.6F, 0.6F, 0.4F, false, 0.0F, 0.0F, null),
                  this.x,
                  this.y,
                  this.z,
                  (this.random.nextDouble() - 0.5) * 0.03,
                  (this.random.nextDouble() - 0.5) * 0.03,
                  (this.random.nextDouble() - 0.5) * 0.03
               );
            }
         }
      }
   }

   public static class Provider implements ParticleProvider<PlasmaParticleOptions> {
      private final SpriteSet sprites;

      public Provider(SpriteSet sprites) {
         this.sprites = sprites;
      }

      @Override
      public Particle createParticle(
         PlasmaParticleOptions type, ClientLevel level, double x, double y, double z, double xd, double yd, double zd, RandomSource random
      ) {
         return new PlasmaParticle(level, x, y, z, xd, yd, zd, type, this.sprites);
      }
   }
}
