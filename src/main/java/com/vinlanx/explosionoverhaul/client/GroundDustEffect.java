package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.Config;
import com.vinlanx.explosionoverhaul.SmokeParticleOptions;
import java.awt.Color;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.CollisionContext;

public class GroundDustEffect {
   private final ClientLevel level;
   private final Vec3 initialPosition;
   private final Random random = new Random();
   private int age = 0;
   private final int maxAge;
   private final float maxRadius;
   private final float particleBaseSize;
   private final int particlesPerTick;
   private Color currentDustColor = new Color(128, 128, 128);
   private boolean finished = false;
   private final int raycastFrequency;

   public GroundDustEffect(Vec3 position, float power) {
      this.level = Minecraft.getInstance().level;
      this.initialPosition = position;
      double qualityMultiplier = Config.CLIENT.groundDustQuality.get();
      this.raycastFrequency = Config.CLIENT.groundDustRaycastFrequency.get();
      float powerFraction = Mth.clamp(power / 100.0F, 0.0F, 1.0F);
      int calculatedParticles = (int)(Mth.lerp(powerFraction, 40.0F, 200.0F) * qualityMultiplier);
      int calculatedMaxAge = (int)(Mth.lerp(powerFraction, 30.0F, 70.0F) * qualityMultiplier);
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
      this.maxRadius = power * this.calculateRadiusMultiplier(power);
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

   private Color getDustColorForState(BlockState state) {
      if (state.is(BlockTags.LEAVES) || state.getMapColor(this.level, BlockPos.ZERO) == MapColor.NONE) {
         return null;
      } else if (state.is(Blocks.GRASS_BLOCK)) {
         return new Color(Blocks.DIRT.defaultBlockState().getMapColor(this.level, BlockPos.ZERO).col);
      } else if (state.is(Blocks.SNOW) || state.is(Blocks.SNOW_BLOCK)) {
         return new Color(Blocks.SNOW_BLOCK.defaultBlockState().getMapColor(this.level, BlockPos.ZERO).col);
      } else {
         return new Color(state.getMapColor(this.level, BlockPos.ZERO).col);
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
            if (this.age % 10 == 0) {
               double checkAngle = this.random.nextDouble() * 2.0 * Math.PI;
               double checkX = this.initialPosition.x + Math.cos(checkAngle) * currentRadius;
               double checkZ = this.initialPosition.z + Math.sin(checkAngle) * currentRadius;
               BlockHitResult hitResult = this.level.clip(
                  new ClipContext(
                     new Vec3(checkX, this.initialPosition.y + 15.0, checkZ),
                     new Vec3(checkX, this.initialPosition.y - 15.0, checkZ),
                     Block.COLLIDER,
                     Fluid.NONE,
                     CollisionContext.empty()
                  )
               );
               if (hitResult.getType() == Type.BLOCK) {
                  Color newColor = this.getDustColorForState(this.level.getBlockState(hitResult.getBlockPos()));
                  if (newColor != null) {
                     this.currentDustColor = newColor;
                  }
               }
            }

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
               double motionStrength = Mth.lerp(1.0F - progress, 0.05F, 0.45F);
               double motionX = direction.x * motionStrength + (this.random.nextDouble() - 0.5) * 0.05;
               double motionZ = direction.z * motionStrength + (this.random.nextDouble() - 0.5) * 0.05;
               double motionY = (this.random.nextDouble() - 0.5) * 0.02;
               Vec3 windDirection = ExplosionWindController.getWindDirection();
               double windSpeed = ExplosionWindController.computeDustSpeed(0.0);
               if (windDirection != Vec3.ZERO && windSpeed > 0.0) {
                  motionX += windDirection.x * windSpeed * 0.65;
                  motionZ += windDirection.z * windSpeed * 0.65;
               }

               int lifetime = 100 + this.random.nextInt(60);
               float r, g, b, a, scale;
               if (radiusFrac <= 0.2) {
                  r = g = b = 0.2F;
                  a = 0.9F;
                  scale = this.particleBaseSize * 0.5F;
               } else if (radiusFrac <= 0.65) {
                  r = g = b = 0.4F;
                  a = 0.6F;
                  scale = this.particleBaseSize * 0.75F;
               } else {
                  r = this.currentDustColor.getRed() / 255.0F;
                  g = this.currentDustColor.getGreen() / 255.0F;
                  b = this.currentDustColor.getBlue() / 255.0F;
                  a = 0.35F;
                  scale = this.particleBaseSize;
               }

               SmokeParticleOptions options = new SmokeParticleOptions(
                  scale * (0.8F + this.random.nextFloat() * 0.4F), lifetime, r, g, b, a, false, (float)windSpeed, 0.0F, null
               );
               this.level.addAlwaysVisibleParticle(options, true, spawnX, cachedY + 0.2, spawnZ, motionX, motionY, motionZ);
            }
         }
      }
   }

   public boolean isFinished() {
      return this.finished;
   }
}
