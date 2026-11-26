package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public class ScanInfoPacket implements CustomPacketPayload {
   public static final Type<ScanInfoPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "scan_info"));
   public static final StreamCodec<FriendlyByteBuf, ScanInfoPacket> STREAM_CODEC = StreamCodec.of((buf, msg) -> msg.encode(buf), ScanInfoPacket::decode);
   private final boolean show;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public ScanInfoPacket(boolean show) {
      this.show = show;
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.show);
   }

   public static ScanInfoPacket decode(FriendlyByteBuf buf) {
      boolean show = buf.readBoolean();
      return new ScanInfoPacket(show);
   }

   public void handle(Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ScanInfoHUD.setVisible(this.show));
      ctx.get().setPacketHandled(true);
   }
}

