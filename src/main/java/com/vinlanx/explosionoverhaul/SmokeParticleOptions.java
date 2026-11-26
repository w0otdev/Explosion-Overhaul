package com.vinlanx.explosionoverhaul;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

public class SmokeParticleOptions implements ParticleOptions {
   public static final MapCodec<SmokeParticleOptions> CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(
            Codec.FLOAT.fieldOf("scale").forGetter(SmokeParticleOptions::getScale),
            Codec.INT.fieldOf("lifetime").forGetter(SmokeParticleOptions::getLifetime),
            Codec.FLOAT.fieldOf("r").forGetter(SmokeParticleOptions::getRed),
            Codec.FLOAT.fieldOf("g").forGetter(SmokeParticleOptions::getGreen),
            Codec.FLOAT.fieldOf("b").forGetter(SmokeParticleOptions::getBlue),
            Codec.FLOAT.fieldOf("a").forGetter(SmokeParticleOptions::getAlpha),
            Codec.BOOL.fieldOf("isHeavy").forGetter(SmokeParticleOptions::isHeavy),
            Codec.FLOAT.fieldOf("windSpeed").forGetter(SmokeParticleOptions::getWindSpeed),
            Codec.FLOAT.fieldOf("heightPercent").forGetter(SmokeParticleOptions::getHeightPercent)
         )
         .apply(
            instance,
            (scale, lifetime, r, g, b, a, isHeavy, windSpeed, heightPercent) -> new SmokeParticleOptions(
               scale, lifetime, r, g, b, a, isHeavy, windSpeed, heightPercent, null
            )
         )
   );
   public static final StreamCodec<RegistryFriendlyByteBuf, SmokeParticleOptions> STREAM_CODEC = StreamCodec.ofMember(
      SmokeParticleOptions::writeToNetwork,
      buffer -> new SmokeParticleOptions(
         buffer.readFloat(),
         buffer.readInt(),
         buffer.readFloat(),
         buffer.readFloat(),
         buffer.readFloat(),
         buffer.readFloat(),
         buffer.readBoolean(),
         buffer.readFloat(),
         buffer.readFloat(),
         null
      )
   );
   private final float scale;
   private final int lifetime;
   private final float r;
   private final float g;
   private final float b;
   private final float a;
   private final boolean isHeavy;
   private final float windSpeed;
   private final float heightPercent;
   private final SpriteSet sprites;

   public SmokeParticleOptions(
      float scale, int lifetime, float r, float g, float b, float a, boolean isHeavy, float windSpeed, float heightPercent, SpriteSet sprites
   ) {
      this.scale = scale;
      this.lifetime = lifetime;
      this.r = r;
      this.g = g;
      this.b = b;
      this.a = a;
      this.isHeavy = isHeavy;
      this.windSpeed = windSpeed;
      this.heightPercent = heightPercent;
      this.sprites = sprites;
   }

   public SmokeParticleOptions(float scale, int lifetime, float r, float g, float b, float a, SpriteSet sprites) {
      this(scale, lifetime, r, g, b, a, false, 0.0F, 0.0F, sprites);
   }

   @Override
   public ParticleType<?> getType() {
      return ModParticles.CUSTOM_SMOKE.get();
   }

   public void writeToNetwork(FriendlyByteBuf buffer) {
      buffer.writeFloat(this.scale);
      buffer.writeInt(this.lifetime);
      buffer.writeFloat(this.r);
      buffer.writeFloat(this.g);
      buffer.writeFloat(this.b);
      buffer.writeFloat(this.a);
      buffer.writeBoolean(this.isHeavy);
      buffer.writeFloat(this.windSpeed);
      buffer.writeFloat(this.heightPercent);
   }

   public String writeToString() {
      return String.format(
         Locale.ROOT,
         "%s %.2f %d %.2f %.2f %.2f %.2f %b",
         BuiltInRegistries.PARTICLE_TYPE.getKey(ModParticles.CUSTOM_SMOKE.get()),
         this.scale,
         this.lifetime,
         this.r,
         this.g,
         this.b,
         this.a,
         this.isHeavy
      );
   }

   public float getScale() {
      return this.scale;
   }

   public int getLifetime() {
      return this.lifetime;
   }

   public float getRed() {
      return this.r;
   }

   public float getGreen() {
      return this.g;
   }

   public float getBlue() {
      return this.b;
   }

   public float getAlpha() {
      return this.a;
   }

   public boolean isHeavy() {
      return this.isHeavy;
   }

   public float getWindSpeed() {
      return this.windSpeed;
   }

   public float getHeightPercent() {
      return this.heightPercent;
   }

   public SpriteSet getSprites() {
      return this.sprites;
   }
}
