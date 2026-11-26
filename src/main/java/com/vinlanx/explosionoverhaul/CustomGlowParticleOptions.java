package com.vinlanx.explosionoverhaul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

public class CustomGlowParticleOptions implements ParticleOptions {
   public static final MapCodec<CustomGlowParticleOptions> CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(
            Codec.INT.fieldOf("zone").forGetter(CustomGlowParticleOptions::getZone),
            Codec.FLOAT.fieldOf("power").forGetter(CustomGlowParticleOptions::getPower),
            Codec.FLOAT.fieldOf("scale").forGetter(CustomGlowParticleOptions::getScale),
            Codec.INT.fieldOf("animationType").forGetter(CustomGlowParticleOptions::getAnimationType),
            Codec.FLOAT.fieldOf("centerY").forGetter(CustomGlowParticleOptions::getCenterY),
            Codec.FLOAT.fieldOf("maxRadius").forGetter(CustomGlowParticleOptions::getMaxRadius),
            Codec.FLOAT.fieldOf("heightPercent").forGetter(CustomGlowParticleOptions::getHeightPercent)
         )
         .apply(instance, CustomGlowParticleOptions::new)
   );
   public static final StreamCodec<RegistryFriendlyByteBuf, CustomGlowParticleOptions> STREAM_CODEC = StreamCodec.ofMember(
      CustomGlowParticleOptions::writeToNetwork,
      buffer -> new CustomGlowParticleOptions(
         buffer.readInt(), buffer.readFloat(), buffer.readFloat(), buffer.readInt(), buffer.readFloat(), buffer.readFloat(), buffer.readFloat()
      )
   );
   private final int zone;
   private final float power;
   private final float scale;
   private final int animationType;
   private final float centerY;
   private final float maxRadius;
   private final float heightPercent;

   public CustomGlowParticleOptions(int zone, float power, float scale, int animationType, float centerY, float maxRadius, float heightPercent) {
      this.zone = zone;
      this.power = power;
      this.scale = scale;
      this.animationType = animationType;
      this.centerY = centerY;
      this.maxRadius = maxRadius;
      this.heightPercent = heightPercent;
   }

   public CustomGlowParticleOptions(int zone, float power, float scale, int animationType) {
      this(zone, power, scale, animationType, 0.0F, Math.max(1.0F, power * 2.0F), 0.0F);
   }

   public CustomGlowParticleOptions(int zone, float power, float scale) {
      this(zone, power, scale, 0, 0.0F, Math.max(1.0F, power * 2.0F), 0.0F);
   }

   @Override
   public ParticleType<?> getType() {
      return ModParticles.CUSTOM_GLOW.get();
   }

   public void writeToNetwork(FriendlyByteBuf buffer) {
      buffer.writeInt(this.zone);
      buffer.writeFloat(this.power);
      buffer.writeFloat(this.scale);
      buffer.writeInt(this.animationType);
      buffer.writeFloat(this.centerY);
      buffer.writeFloat(this.maxRadius);
      buffer.writeFloat(this.heightPercent);
   }

   public String writeToString() {
      return String.format(
         Locale.ROOT,
         "%s %d %.2f %.2f %d %.2f %.2f %.2f",
         BuiltInRegistries.PARTICLE_TYPE.getKey(ModParticles.CUSTOM_GLOW.get()),
         this.zone,
         this.power,
         this.scale,
         this.animationType,
         this.centerY,
         this.maxRadius,
         this.heightPercent
      );
   }

   public int getZone() {
      return this.zone;
   }

   public float getPower() {
      return this.power;
   }

   public float getScale() {
      return this.scale;
   }

   public int getAnimationType() {
      return this.animationType;
   }

   public float getCenterY() {
      return this.centerY;
   }

   public float getMaxRadius() {
      return this.maxRadius;
   }

   public float getHeightPercent() {
      return this.heightPercent;
   }
}
