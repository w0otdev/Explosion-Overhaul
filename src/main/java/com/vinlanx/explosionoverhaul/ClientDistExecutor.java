package com.vinlanx.explosionoverhaul;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;

public final class ClientDistExecutor {
   private ClientDistExecutor() {
   }

   public static void run(Runnable runnable) {
      if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
         runnable.run();
      }
   }
}
