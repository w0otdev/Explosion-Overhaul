package com.vinlanx.explosionoverhaul;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ScanPromptHUD {
   private static boolean isVisible = false;

   public static boolean isVisible() {
      return isVisible;
   }

   public static void setVisible(boolean visible) {
      isVisible = visible;
      if (!visible) {
         ScanInfoHUD.setVisible(false);
      }
   }

   public static void render(GuiGraphicsExtractor graphics) {
   }
}
