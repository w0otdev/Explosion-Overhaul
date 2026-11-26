package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;

public class ModParticles {
   private static final ParticleType<CustomGlowParticleOptions> CUSTOM_GLOW_INSTANCE = Registry.register(
      BuiltInRegistries.PARTICLE_TYPE,
      Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "custom_glow"),
      FabricParticleTypes.complex(true, CustomGlowParticleOptions.CODEC, CustomGlowParticleOptions.STREAM_CODEC)
   );

   private static final ParticleType<PlasmaParticleOptions> PLASMA_INSTANCE = Registry.register(
      BuiltInRegistries.PARTICLE_TYPE,
      Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "plasma"),
      FabricParticleTypes.complex(false, PlasmaParticleOptions.CODEC, PlasmaParticleOptions.STREAM_CODEC)
   );

   private static final ParticleType<SmokeParticleOptions> CUSTOM_SMOKE_INSTANCE = Registry.register(
      BuiltInRegistries.PARTICLE_TYPE,
      Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "smoke"),
      FabricParticleTypes.complex(false, SmokeParticleOptions.CODEC, SmokeParticleOptions.STREAM_CODEC)
   );

   private static final SimpleParticleType LINE_SPARK_INSTANCE = Registry.register(
      BuiltInRegistries.PARTICLE_TYPE,
      Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "line_spark"),
      FabricParticleTypes.simple(true)
   );

   public static final Supplier<ParticleType<CustomGlowParticleOptions>> CUSTOM_GLOW = () -> CUSTOM_GLOW_INSTANCE;
   public static final Supplier<ParticleType<PlasmaParticleOptions>> PLASMA = () -> PLASMA_INSTANCE;
   public static final Supplier<ParticleType<SmokeParticleOptions>> CUSTOM_SMOKE = () -> CUSTOM_SMOKE_INSTANCE;
   public static final Supplier<SimpleParticleType> LINE_SPARK = () -> LINE_SPARK_INSTANCE;

   public static void register() {
   }
}
