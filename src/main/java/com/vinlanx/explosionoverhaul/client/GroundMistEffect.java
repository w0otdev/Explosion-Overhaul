package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.Config;
import com.vinlanx.explosionoverhaul.SmokeParticleOptions;
import java.awt.Color;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;

public class GroundMistEffect {
   private final ClientLevel level;
   private final Vec3 initialPosition;
   private final Random random = new Random();
   private int age = 0;
   private final int maxAge;
   private final float maxRadius;
   private final float particleBaseSize;
   private final int particlesPerTick;
   private final Color currentMistColor = new Color(255, 255, 255);
   private boolean finished = false;
   private final int raycastFrequency;

   public GroundMistEffect(Vec3 position, float power) {
      this.level = Minecraft.getInstance().level;
      this.initialPosition = position;
      double qualityMultiplier = Config.CLIENT.groundMistQuality.get();
      this.raycastFrequency = Config.CLIENT.groundMistRaycastFrequency.get();
      float powerFraction = Mth.clamp(power / 100.0F, 0.0F, 1.0F);
      int calculatedParticles = (int)(Mth.lerp(powerFraction, 40.0F, 200.0F) * qualityMultiplier * 1.5);
      int calculatedMaxAge = (int)(Mth.lerp(powerFraction, 30.0F, 70.0F) * qualityMultiplier / 3.0);
      if (qualityMultiplier > 0.0) {
         if (calculatedParticles == 0) {
            calculatedParticles = 1;
         }
         if (calculatedMaxAge == 0) {
            calculatedMaxAge = 1;
         }
      }
      this.particlesPerTick = calculatedParticles;
      this.maxAge = calculatedMaxAge;
      this.maxRadius = power * this.calculateRadiusMultiplier(power) * 3.0F;
      this.particleBaseSize = Mth.lerp(powerFraction, 1.0F, 12.0F);
   }

   private float calculateRadiusMultiplier(float power) {
      if (power <= 5.0F) {
         return 2.0F;
      } else if (power <= 40.0F) {
         return Mth.lerp((power - 5.0F) / 35.0F, 2.0F, 4.0F);
      } else if (power <= 80.0F) {
         return Mth.lerp((power - 40.0F) / 40.0F, 4.0F, 5.0F);
      } else {
         return power <= 100.0F ? Mth.lerp((power - 80.0F) / 20.0F, 5.0F, 7.0F) : 7.0F;
      }
   }

   public void tick() {
      if (!this.finished && this.level != null) {
         this.age++;
         if (this.age > this.maxAge) {
            this.finished = true;
         } else {
            float progress = (float)this.age / this.maxAge;
            float easedProgress = 1.0F - (float)Math.pow(1.0F - progress, 3.0);
            float currentRadius = this.maxRadius * easedProgress;

            double cachedY = this.initialPosition.y;
            for (int i = 0; i < this.particlesPerTick; i++) {
               double angle = (double)i / this.particlesPerTick * 2.0 * Math.PI + (this.random.nextDouble() - 0.5) * 0.1;
               double radiusFrac = this.random.nextDouble();
               double spawnRadius = currentRadius * (0.6 + radiusFrac * 0.4);
               double spawnX = this.initialPosition.x + Math.cos(angle) * spawnRadius;
               double spawnZ = this.initialPosition.z + Math.sin(angle) * spawnRadius;
               if (i % this.raycastFrequency == 0) {
                  BlockHitResult hitResult = this.level.clip(
                     new ClipContext(
                        new Vec3(spawnX, this.initialPosition.y + 15.0, spawnZ),
                        new Vec3(spawnX, this.initialPosition.y - 15.0, spawnZ),
                        Block.COLLIDER,
                        Fluid.NONE,
                        CollisionContext.empty()
                     )
                  );
                  if (hitResult.getType() != Type.BLOCK) {
                     continue;
                  }
                  cachedY = hitResult.getLocation().y;
               }

               Vec3 direction = new Vec3(spawnX - this.initialPosition.x, 0.0, spawnZ - this.initialPosition.z).normalize();
               double motionStrength = Mth.lerp(1.0F - progress, 0.02F, 0.15F);
               double motionX = direction.x * motionStrength + (this.random.nextDouble() - 0.5) * 0.02;
               double motionZ = direction.z * motionStrength + (this.random.nextDouble() - 0.5) * 0.02;
               double motionY = -0.01 - this.random.nextDouble() * 0.02;
               int lifetime = 100 + this.random.nextInt(60);
               float r, g, b, a, scale;
               if (radiusFrac <= 0.2) {
                  r = g = b = 0.8F;
                  a = 0.3F;
                  scale = this.particleBaseSize * 0.1667F;
               } else if (radiusFrac <= 0.65) {
                  r = g = b = 0.9F;
                  a = 0.2F;
                  scale = this.particleBaseSize * 0.25F;
               } else {
                  r = this.currentMistColor.getRed() / 255.0F;
                  g = this.currentMistColor.getGreen() / 255.0F;
                  b = this.currentMistColor.getBlue() / 255.0F;
                  a = 0.15F;
                  scale = this.particleBaseSize * 0.333F;
               }

               SmokeParticleOptions options = new SmokeParticleOptions(
                  scale * (0.8F + this.random.nextFloat() * 0.4F), lifetime, r, g, b, a, false, 0.0F, 0.0F, null
               );
               this.level.addAlwaysVisibleParticle(options, true, spawnX, cachedY + 0.05, spawnZ, motionX, motionY, motionZ);
            }
         }
      }
   }

   public boolean isFinished() {
      return this.finished;
   }
}
