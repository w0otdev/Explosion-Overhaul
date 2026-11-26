package com.vinlanx.explosionoverhaul.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import com.vinlanx.explosionoverhaul.ExplosionOverhaul;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class ModKeyMappings {
   public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
      Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "main")
   );
   public static final KeyMapping ACCEPT_SCAN = new KeyMapping("key.explosionoverhaul.accept_scan", Type.KEYBOARD, 49, CATEGORY);
   public static final KeyMapping DECLINE_SCAN = new KeyMapping("key.explosionoverhaul.decline_scan", Type.KEYBOARD, 50, CATEGORY);
   public static final KeyMapping INFO_SCAN = new KeyMapping("key.explosionoverhaul.info_scan", Type.KEYBOARD, 51, CATEGORY);

   public static void register() {
      KeyMappingHelper.registerKeyMapping(ACCEPT_SCAN);
      KeyMappingHelper.registerKeyMapping(DECLINE_SCAN);
      KeyMappingHelper.registerKeyMapping(INFO_SCAN);
   }
}
