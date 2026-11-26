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

public class PlasmaParticleOptions implements ParticleOptions {
   public static final MapCodec<PlasmaParticleOptions> CODEC = RecordCodecBuilder.mapCodec(
      instance -> instance.group(Codec.FLOAT.fieldOf("power").forGetter(PlasmaParticleOptions::getPower)).apply(instance, PlasmaParticleOptions::new)
   );
   public static final StreamCodec<RegistryFriendlyByteBuf, PlasmaParticleOptions> STREAM_CODEC = StreamCodec.ofMember(
      PlasmaParticleOptions::writeToNetwork, buffer -> new PlasmaParticleOptions(buffer.readFloat())
   );
   private final float power;

   public PlasmaParticleOptions(float power) {
      this.power = power;
   }

   @Override
   public ParticleType<?> getType() {
      return ModParticles.PLASMA.get();
   }

   public void writeToNetwork(FriendlyByteBuf buffer) {
      buffer.writeFloat(this.power);
   }

   public String writeToString() {
      return String.format(Locale.ROOT, "%s %.2f", BuiltInRegistries.PARTICLE_TYPE.getKey(ModParticles.PLASMA.get()), this.power);
   }

   public float getPower() {
      return this.power;
   }
}
