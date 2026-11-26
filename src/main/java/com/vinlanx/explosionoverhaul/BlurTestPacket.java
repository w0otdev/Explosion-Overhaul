package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.Blur;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public class BlurTestPacket implements CustomPacketPayload {
   public static final Type<BlurTestPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "blur_test"));
   public static final StreamCodec<FriendlyByteBuf, BlurTestPacket> STREAM_CODEC = StreamCodec.of((buf, msg) -> encode(msg, buf), BlurTestPacket::decode);
   private final int durationSeconds;

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public BlurTestPacket(int durationSeconds) {
      this.durationSeconds = durationSeconds;
   }

   public static void encode(BlurTestPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.durationSeconds);
   }

   public static BlurTestPacket decode(FriendlyByteBuf buf) {
      return new BlurTestPacket(buf.readInt());
   }

   public static void handle(BlurTestPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
      NetworkEvent.Context ctx = ctxSupplier.get();
      ctx.enqueueWork(() -> ClientDistExecutor.run(() -> Blur.start(msg.durationSeconds)));
      ctx.setPacketHandled(true);
   }
}
