package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public class ScanLoadPromptPacket implements CustomPacketPayload {
   public static final Type<ScanLoadPromptPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "scan_load_prompt"));
   public static final StreamCodec<FriendlyByteBuf, ScanLoadPromptPacket> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> encode(msg, buf), ScanLoadPromptPacket::decode
   );
   private final boolean showPrompt;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public ScanLoadPromptPacket(boolean showPrompt) {
      this.showPrompt = showPrompt;
   }

   public static void encode(ScanLoadPromptPacket msg, FriendlyByteBuf buf) {
      buf.writeBoolean(msg.showPrompt);
   }

   public static ScanLoadPromptPacket decode(FriendlyByteBuf buf) {
      return new ScanLoadPromptPacket(buf.readBoolean());
   }

   public static void handle(ScanLoadPromptPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ScanLoadPromptHUD.setVisible(msg.showPrompt));
      ctx.get().setPacketHandled(true);
   }
}

