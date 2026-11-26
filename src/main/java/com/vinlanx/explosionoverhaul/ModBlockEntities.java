package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class ModBlockEntities {
   private static final BlockEntityType<VinlanxTheLightBlockEntity> VINLANX_THE_LIGHT_INSTANCE = Registry.register(
      BuiltInRegistries.BLOCK_ENTITY_TYPE,
      Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "vinlanx_the_light"),
      FabricBlockEntityTypeBuilder.create(VinlanxTheLightBlockEntity::new, ModBlocks.VINLANX_THE_LIGHT.get()).build()
   );
   public static final Supplier<BlockEntityType<VinlanxTheLightBlockEntity>> VINLANX_THE_LIGHT = () -> VINLANX_THE_LIGHT_INSTANCE;

   public static void register() {
   }
}
