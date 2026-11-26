package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Block;

public class ModBlocks {
   private static final Identifier VINLANX_THE_LIGHT_ID = Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "vinlanx_the_light");
   private static final Block VINLANX_THE_LIGHT_INSTANCE = Registry.register(
      BuiltInRegistries.BLOCK,
      VINLANX_THE_LIGHT_ID,
      new VinlanxTheLightBlock(VinlanxTheLightBlock.defaultProperties(VINLANX_THE_LIGHT_ID))
   );
   public static final Supplier<Block> VINLANX_THE_LIGHT = () -> VINLANX_THE_LIGHT_INSTANCE;

   public static void register() {
   }
}
