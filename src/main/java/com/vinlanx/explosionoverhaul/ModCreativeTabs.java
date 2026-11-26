package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

public class ModCreativeTabs {
   private static final CreativeModeTab MAIN_INSTANCE = Registry.register(
      BuiltInRegistries.CREATIVE_MODE_TAB,
      Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "main"),
      FabricCreativeModeTab.builder()
         .icon(() -> new ItemStack(ModItems.MOD_LOGO.get()))
         .title(Component.translatable("itemGroup.explosionoverhaul.main"))
         .displayItems((parameters, output) -> output.accept(ModItems.VINLANX_THE_LIGHT.get()))
         .build()
   );
   public static final Supplier<CreativeModeTab> MAIN = () -> MAIN_INSTANCE;

   public static void register() {
   }
}
