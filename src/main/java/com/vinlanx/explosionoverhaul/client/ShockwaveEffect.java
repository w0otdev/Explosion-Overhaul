package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.Config;
import java.util.Random;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class ShockwaveEffect {
   private final ClientLevel level;
   private final Vec3 position;
   private final float power;
   private final Random random = new Random();
   private int age = 0;
   private final int maxAge;
   private final float maxRadius;
   private final int particlesPerTick;
   private final float shellThickness;
   private boolean finished = false;

   public ShockwaveEffect(Vec3 position, float power) {
      this.level = Minecraft.getInstance().level;
      this.position = position;
      this.power = power;
      float powerFraction = Mth.inverseLerp(this.power, 5.0F, 100.0F);
      this.maxAge = (int)Mth.lerp(powerFraction, 4.0F, 7.0F);
      float fireballPowerFraction = Mth.clamp(power, 1.0F, 100.0F) / 100.0F;
      float fireballRadius = Mth.lerp(fireballPowerFraction, 3.0F, 40.0F);
      float normalizedPowerSqrt = Mth.inverseLerp((float)Math.sqrt(power), (float)Math.sqrt(5.0), (float)Math.sqrt(100.0));
      float shockwaveMultiplier = Mth.lerp(normalizedPowerSqrt, 2.0F, 8.0F);
      this.maxRadius = fireballRadius * shockwaveMultiplier * 3.0F;
      this.particlesPerTick = (int)Mth.lerp(powerFraction, 70.0F, 400.0F);
      this.shellThickness = Mth.lerp(powerFraction, 0.5F, 4.0F);
   }

   public void tick() {
      if (!this.finished && this.level != null) {
         if (!Config.CLIENT.enableShockwaveEffect.get()) {
            this.finished = true;
         } else {
            this.age++;
            if (this.age > this.maxAge) {
               this.finished = true;
            } else {
               float progress = (float)this.age / this.maxAge;
               float easedProgress = Mth.sin(progress * (float)Math.PI / 2.0F);
               float currentRadius = this.maxRadius * easedProgress;

               for (int i = 0; i < this.particlesPerTick; i++) {
                  double u = this.random.nextDouble();
                  double v = this.random.nextDouble();
                  double theta = (Math.PI * 2) * u;
                  double phi = Math.acos(2.0 * v - 1.0);
                  float radiusOffset = (this.random.nextFloat() - 0.5F) * this.shellThickness;
                  float finalRadius = Math.max(0.0F, currentRadius + radiusOffset);

                  Vec3 particlePos = this.position.add(
                     finalRadius * Math.sin(phi) * Math.cos(theta),
                     finalRadius * Math.sin(phi) * Math.sin(theta),
                     finalRadius * Math.cos(phi)
                  );
                  this.level.addAlwaysVisibleParticle(ParticleTypes.EXPLOSION, true, particlePos.x, particlePos.y, particlePos.z, 0.0, 0.0, 0.0);
               }
            }
         }
      }
   }

   public boolean isFinished() {
      return this.finished;
   }
}
