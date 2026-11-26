package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.ClientEffects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public class CameraShakePacket implements CustomPacketPayload {
   public static final Type<CameraShakePacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "camera_shake"));
   public static final StreamCodec<FriendlyByteBuf, CameraShakePacket> STREAM_CODEC = StreamCodec.of((buf, msg) -> encode(msg, buf), CameraShakePacket::decode);
   private final float intensity;
   private final int durationTicks;
   private final float pushIntensity;
   private final int delayTicks;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public CameraShakePacket(float intensity, int durationTicks, float pushIntensity, int delayTicks) {
      this.intensity = intensity;
      this.durationTicks = durationTicks;
      this.pushIntensity = pushIntensity;
      this.delayTicks = delayTicks;
   }

   public static void encode(CameraShakePacket msg, FriendlyByteBuf buf) {
      buf.writeFloat(msg.intensity);
      buf.writeInt(msg.durationTicks);
      buf.writeFloat(msg.pushIntensity);
      buf.writeInt(msg.delayTicks);
   }

   public static CameraShakePacket decode(FriendlyByteBuf buf) {
      return new CameraShakePacket(buf.readFloat(), buf.readInt(), buf.readFloat(), buf.readInt());
   }

   public static void handle(CameraShakePacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get()
         .enqueueWork(
            () -> ClientDistExecutor.run(
               () -> ClientEffects.triggerDelayedCameraShake(msg.getIntensity(), msg.getDurationTicks(), msg.getPushIntensity(), msg.getDelayTicks())
            )
         );
      ctx.get().setPacketHandled(true);
   }

   public float getIntensity() {
      return this.intensity;
   }

   public int getDurationTicks() {
      return this.durationTicks;
   }

   public float getPushIntensity() {
      return this.pushIntensity;
   }

   public int getDelayTicks() {
      return this.delayTicks;
   }
}

