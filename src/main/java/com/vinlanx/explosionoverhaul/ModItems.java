package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Item.Properties;

public class ModItems {
   private static final Identifier VINLANX_THE_LIGHT_ID = Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "vinlanx_the_light");
   private static final Identifier MOD_LOGO_ID = Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "mod_logo");

   private static final Item VINLANX_THE_LIGHT_INSTANCE = Registry.register(
      BuiltInRegistries.ITEM,
      VINLANX_THE_LIGHT_ID,
      new VinlanxTheLightItem(
         ModBlocks.VINLANX_THE_LIGHT.get(),
         new Properties().setId(ResourceKey.create(Registries.ITEM, VINLANX_THE_LIGHT_ID)).useBlockDescriptionPrefix()
      )
   );

   private static final Item MOD_LOGO_INSTANCE = Registry.register(
      BuiltInRegistries.ITEM,
      MOD_LOGO_ID,
      new Item(new Properties().setId(ResourceKey.create(Registries.ITEM, MOD_LOGO_ID)))
   );

   public static final Supplier<Item> VINLANX_THE_LIGHT = () -> VINLANX_THE_LIGHT_INSTANCE;
   public static final Supplier<Item> MOD_LOGO = () -> MOD_LOGO_INSTANCE;

   public static void register() {
   }
}
