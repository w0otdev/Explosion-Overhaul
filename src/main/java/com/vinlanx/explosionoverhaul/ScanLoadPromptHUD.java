package com.vinlanx.explosionoverhaul;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ScanLoadPromptHUD {
   private static boolean isVisible = false;

   public static boolean isVisible() {
      return isVisible;
   }

   public static void setVisible(boolean visible) {
      isVisible = visible;
      if (!visible) {
         ScanLoadInfoHUD.setVisible(false);
      }
   }

   public static void render(GuiGraphicsExtractor graphics) {
   }
}
