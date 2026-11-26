package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.CameraShakeConcussionEffect;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public class CameraShakeConcussionPacket implements CustomPacketPayload {
   public static final Type<CameraShakeConcussionPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "camera_shake_concussion"));
   public static final StreamCodec<FriendlyByteBuf, CameraShakeConcussionPacket> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> encode(msg, buf), CameraShakeConcussionPacket::decode
   );
   private final int durationSeconds;
   private final float intensity;

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public CameraShakeConcussionPacket(int durationSeconds, float intensity) {
      this.durationSeconds = durationSeconds;
      this.intensity = intensity;
   }

   public static void encode(CameraShakeConcussionPacket msg, FriendlyByteBuf buf) {
      buf.writeInt(msg.durationSeconds);
      buf.writeFloat(msg.intensity);
   }

   public static CameraShakeConcussionPacket decode(FriendlyByteBuf buf) {
      return new CameraShakeConcussionPacket(buf.readInt(), buf.readFloat());
   }

   public static void handle(CameraShakeConcussionPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
      NetworkEvent.Context ctx = ctxSupplier.get();
      ctx.enqueueWork(() -> ClientDistExecutor.run(() -> CameraShakeConcussionEffect.start(msg.durationSeconds, msg.intensity)));
      ctx.setPacketHandled(true);
   }
}
