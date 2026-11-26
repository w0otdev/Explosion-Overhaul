package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public class ScanControlPacket implements CustomPacketPayload {
   public static final Type<ScanControlPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "scan_control"));
   public static final StreamCodec<FriendlyByteBuf, ScanControlPacket> STREAM_CODEC = StreamCodec.of((buf, msg) -> encode(msg, buf), ScanControlPacket::decode);
   private final boolean startScan;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public ScanControlPacket(boolean startScan) {
      this.startScan = startScan;
   }

   public static void encode(ScanControlPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.startScan);
   }

   public static ScanControlPacket decode(FriendlyByteBuf buf) {
      return new ScanControlPacket(buf.readBoolean());
   }

   public static void handle(ScanControlPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> {
         ServerPlayer player = ctx.get().getSender();
         if (player != null && BlockIndexManager.isPlayerAuthorized(player)) {
            if (msg.startScan) {
               BlockIndexManager.startManualScan();
            } else {
               BlockIndexManager.cancelManualScan();
            }
         }
      });
      ctx.get().setPacketHandled(true);
   }
}

