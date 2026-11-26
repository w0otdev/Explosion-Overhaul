package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.LowPassConcussionEffect;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public class LowPassTestPacket implements CustomPacketPayload {
   public static final Type<LowPassTestPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "low_pass_test"));
   public static final StreamCodec<FriendlyByteBuf, LowPassTestPacket> STREAM_CODEC = StreamCodec.of((buf, msg) -> encode(msg, buf), LowPassTestPacket::decode);
   private final int durationSeconds;

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public LowPassTestPacket(int durationSeconds) {
      this.durationSeconds = durationSeconds;
   }

   public static void encode(LowPassTestPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.durationSeconds);
   }

   public static LowPassTestPacket decode(FriendlyByteBuf buf) {
      return new LowPassTestPacket(buf.readInt());
   }

   public static void handle(LowPassTestPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
      NetworkEvent.Context ctx = ctxSupplier.get();
      ctx.enqueueWork(() -> ClientDistExecutor.run(() -> LowPassConcussionEffect.start(msg.durationSeconds, 0.5F)));
      ctx.setPacketHandled(true);
   }
}
