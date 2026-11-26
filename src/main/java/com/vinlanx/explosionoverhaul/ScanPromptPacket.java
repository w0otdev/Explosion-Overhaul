package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public class ScanPromptPacket implements CustomPacketPayload {
   public static final Type<ScanPromptPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "scan_prompt"));
   public static final StreamCodec<FriendlyByteBuf, ScanPromptPacket> STREAM_CODEC = StreamCodec.of((buf, msg) -> encode(msg, buf), ScanPromptPacket::decode);
   private final boolean showPrompt;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public ScanPromptPacket(boolean showPrompt) {
      this.showPrompt = showPrompt;
   }

   public static void encode(ScanPromptPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.showPrompt);
   }

   public static ScanPromptPacket decode(FriendlyByteBuf buf) {
      return new ScanPromptPacket(buf.readBoolean());
   }

   public static void handle(ScanPromptPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ScanPromptHUD.setVisible(msg.showPrompt));
      ctx.get().setPacketHandled(true);
   }
}

