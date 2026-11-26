package com.vinlanx.explosionoverhaul;

import net.minecraft.client.gui.GuiGraphicsExtractor;

public class ScanLoadInfoHUD {
   private static boolean isVisible = false;

   public static boolean isVisible() {
      return isVisible;
   }

   public static void setVisible(boolean visible) {
      isVisible = visible;
   }

   public static void render(GuiGraphicsExtractor graphics) {
   }
}
