package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public class ScanLoadControlPacket implements CustomPacketPayload {
   public static final Type<ScanLoadControlPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "scan_load_control"));
   public static final StreamCodec<FriendlyByteBuf, ScanLoadControlPacket> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> encode(msg, buf), ScanLoadControlPacket::decode
   );
   private final boolean loadExisting;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public ScanLoadControlPacket(boolean loadExisting) {
      this.loadExisting = loadExisting;
   }

   public static void encode(ScanLoadControlPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.loadExisting);
   }

   public static ScanLoadControlPacket decode(FriendlyByteBuf buf) {
      return new ScanLoadControlPacket(buf.readBoolean());
   }

   public static void handle(ScanLoadControlPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> {
         ServerPlayer player = ctx.get().getSender();
         if (player != null && BlockIndexManager.isPlayerAuthorized(player)) {
            if (msg.loadExisting) {
               BlockIndexManager.loadExistingData();
            } else {
               BlockIndexManager.startNewScan();
            }
         }
      });
      ctx.get().setPacketHandled(true);
   }
}

