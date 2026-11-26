package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.Config;
import com.vinlanx.explosionoverhaul.CustomGlowParticleOptions;
import com.vinlanx.explosionoverhaul.PlasmaParticleOptions;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class PhysicsBasedExplosionEffect {
   private final ClientLevel level;
   private final Random random;
   private final Vec3 position;
   private final float power;
   private int age = 0;
   private final int maxAge = 8;
   private final float maxRadius;
   private final int particleCount;
   private final float particleScaleBase;
   private boolean finished = false;
   private final int totalSparks;
   private float sparkSpawnAccumulator = 0.0F;
   private final List<Vec3> sparkDirections;
   private int sparkIndex = 0;

   public PhysicsBasedExplosionEffect(Vec3 position, float power) {
      this.position = position;
      this.power = power;
      this.random = new Random();
      this.level = Minecraft.getInstance().level;
      if (this.level == null) {
         this.finished = true;
         this.maxRadius = 0.0F;
         this.particleCount = 0;
         this.particleScaleBase = 0.0F;
         this.totalSparks = 0;
         this.sparkDirections = new ArrayList<>();
      } else {
         float calcPower = Mth.clamp(power, 1.0F, 100.0F);
         float powerFraction = calcPower / 100.0F;
         this.maxRadius = Mth.lerp(powerFraction, 3.0F, 40.0F);
         this.particleCount = (int)Mth.lerp(powerFraction, 40.0F, 400.0F);
         this.particleScaleBase = Mth.lerp(powerFraction, 5.0F, 37.5F);
         this.totalSparks = (int)Mth.lerp(powerFraction, 3.0F, 150.0F);
         this.sparkDirections = new ArrayList<>();
         if (this.totalSparks > 0) {
            double goldenRatio = (1.0 + Math.sqrt(5.0)) / 2.0;
            double angleIncrement = (Math.PI * 2) * goldenRatio;

            for (int i = 0; i < this.totalSparks; i++) {
               double y = 1.0 - (double)i / Math.max(1, this.totalSparks - 1) * 2.0;
               double radius = Math.sqrt(Math.max(0.0, 1.0 - y * y));
               double theta = angleIncrement * i;
               double x = Math.cos(theta) * radius;
               double z = Math.sin(theta) * radius;
               this.sparkDirections.add(new Vec3(x, z, y).normalize());
            }

            Collections.shuffle(this.sparkDirections, this.random);
         }
      }
   }

   public void tick() {
      if (!this.finished) {
         if (!Config.CLIENT.enableExplosionParticles.get()) {
            this.finished = true;
         } else {
            this.age++;
            if (this.age > maxAge) {
               this.finished = true;
            } else {
               if (Config.CLIENT.particleRenderMode.get() == Config.Client.ParticleRenderMode.REALISTIC_2) {
                  this.tickRealistic2();
               } else {
                  this.tickRegular();
               }
            }
         }
      }
   }

   private void tickRealistic2() {
      if (this.age == 1) {
         float progress = this.age / 8.0F;
         float currentRadius = this.maxRadius * (float)Math.pow(progress, 0.4);
         Vec3 particlePos = this.position.add(
            (this.random.nextDouble() - 0.5) * currentRadius,
            (this.random.nextDouble() - 0.5) * currentRadius,
            (this.random.nextDouble() - 0.5) * currentRadius
         );
         Vec3 motion = new Vec3((this.random.nextDouble() - 0.5) * 0.05, (this.random.nextDouble() - 0.5) * 0.05, (this.random.nextDouble() - 0.5) * 0.05);
         double distance3D = particlePos.distanceTo(this.position);
         double heightPercent = this.maxRadius <= 0.0F ? 0.5 : Mth.clamp(distance3D / this.maxRadius, 0.25, 1.0);
         Vec3 windDirection = ExplosionWindController.getWindDirection();
         double glowSpeed = ExplosionWindController.computeGlowSpeed(heightPercent);
         if (windDirection != Vec3.ZERO && glowSpeed > 0.0) {
            motion = motion.add(windDirection.scale(glowSpeed * 0.6));
         }

         double distance = particlePos.distanceTo(this.position);
         int zone = distance / this.maxRadius < 0.4 ? 1 : 0;
         float particleScale = this.particleScaleBase * Config.CLIENT.particleSizeScale.get().floatValue();
         int animationType = this.power <= 5.0F ? 2 : this.random.nextInt(2);

         CustomGlowParticleOptions options = new CustomGlowParticleOptions(
            zone, this.power, particleScale, animationType, (float)this.position.y, this.maxRadius, (float)heightPercent
         );
         this.level.addParticle(options, particlePos.x, particlePos.y, particlePos.z, motion.x, motion.y, motion.z);
      }

      spawnSparks(this.maxRadius * (float)Math.pow(this.age / 8.0F, 0.4));
   }

   private void tickRegular() {
      int particlesThisTick = this.particleCount / 8;
      if (this.age == 8) {
         particlesThisTick = this.particleCount - particlesThisTick * 7;
      }

      float progress = this.age / 8.0F;
      float currentRadius = this.maxRadius * (float)Math.pow(progress, 0.4);

      for (int i = 0; i < particlesThisTick; i++) {
         double u = this.random.nextDouble();
         double v = this.random.nextDouble();
         double theta = (Math.PI * 2) * u;
         double phi = Math.acos(2.0 * v - 1.0);
         Vec3 particlePos = this.position.add(
            currentRadius * Math.sin(phi) * Math.cos(theta),
            currentRadius * Math.sin(phi) * Math.sin(theta),
            currentRadius * Math.cos(phi)
         );
         Vec3 motion = new Vec3((this.random.nextDouble() - 0.5) * 0.05, (this.random.nextDouble() - 0.5) * 0.05, (this.random.nextDouble() - 0.5) * 0.05);
         double distance3D = particlePos.distanceTo(this.position);
         double heightPercent = this.maxRadius <= 0.0F ? 0.5 : Mth.clamp(distance3D / this.maxRadius, 0.25, 1.0);
         Vec3 windDirection = ExplosionWindController.getWindDirection();
         double glowSpeed = ExplosionWindController.computeGlowSpeed(heightPercent);
         if (windDirection != Vec3.ZERO && glowSpeed > 0.0) {
            motion = motion.add(windDirection.scale(glowSpeed * 0.6));
         }

         double distance = particlePos.distanceTo(this.position);
         int zone = distance / this.maxRadius < 0.4 ? 1 : 0;
         float particleScale = this.particleScaleBase * (0.8F + this.random.nextFloat() * 0.4F) * Config.CLIENT.particleSizeScale.get().floatValue();
         int animationType = this.power <= 5.0F ? 2 : this.random.nextInt(2);

         CustomGlowParticleOptions options = new CustomGlowParticleOptions(
            zone, this.power, particleScale, animationType, (float)this.position.y, this.maxRadius, (float)heightPercent
         );
         this.level.addParticle(options, particlePos.x, particlePos.y, particlePos.z, motion.x, motion.y, motion.z);
      }

      spawnSparks(currentRadius);
   }

   private void spawnSparks(float currentRadius) {
      if (this.totalSparks > 0 && this.sparkIndex < this.totalSparks && Config.CLIENT.enablePlasmaParticles.get()) {
         float sparksToSpawnThisTick = this.totalSparks / 8.0F;
         this.sparkSpawnAccumulator += sparksToSpawnThisTick;
         int sparksToActuallySpawn = (int)this.sparkSpawnAccumulator;
         if (sparksToActuallySpawn > 0) {
            this.sparkSpawnAccumulator -= sparksToActuallySpawn;

            for (int j = 0; j < sparksToActuallySpawn && this.sparkIndex < this.totalSparks; j++) {
               Vec3 plasmaMotion = this.sparkDirections.get(this.sparkIndex++);
               Vec3 plasmaSpawnPos = this.position.add(plasmaMotion.scale(currentRadius * 0.8));
               float strongSparkChance = 0.1F;
               if (this.power > 10.0F) {
                  float powerFractionForChance = Mth.inverseLerp(this.power, 10.0F, 100.0F);
                  strongSparkChance = Mth.lerp(powerFractionForChance, 0.1F, 0.35F);
               }

               float force;
               if (this.random.nextFloat() < strongSparkChance) {
                  force = Mth.lerp(this.power / 100.0F, 2.0F, 14.0F) * (0.9F + this.random.nextFloat() * 0.4F);
               } else {
                  force = Mth.lerp(this.power / 100.0F, 1.3F, 6.5F) * (0.6F + this.random.nextFloat() * 0.4F);
               }

               plasmaMotion = plasmaMotion.scale(force);
               PlasmaParticleOptions plasmaOptions = new PlasmaParticleOptions(this.power);
               this.level.addAlwaysVisibleParticle(plasmaOptions, true, plasmaSpawnPos.x, plasmaSpawnPos.y, plasmaSpawnPos.z, plasmaMotion.x, plasmaMotion.y, plasmaMotion.z);
            }
         }
      }
   }

   public boolean isFinished() {
      return this.finished;
   }
}
