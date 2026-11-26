package com.vinlanx.explosionoverhaul;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;

public final class NetworkEvent {
   private NetworkEvent() {
   }

   public static final class Context {
      private final ServerPlayNetworking.Context serverContext;
      private final ClientPlayNetworking.Context clientContext;

      public Context(ServerPlayNetworking.Context serverContext) {
         this.serverContext = serverContext;
         this.clientContext = null;
      }

      public Context(ClientPlayNetworking.Context clientContext) {
         this.serverContext = null;
         this.clientContext = clientContext;
      }

      public void enqueueWork(Runnable runnable) {
         if (this.serverContext != null) {
            this.serverContext.server().execute(runnable);
         } else if (this.clientContext != null) {
            this.clientContext.client().execute(runnable);
         } else {
            runnable.run();
         }
      }

      public void setPacketHandled(boolean handled) {
      }

      public ServerPlayer getSender() {
         return this.serverContext != null ? this.serverContext.player() : null;
      }
   }
}
