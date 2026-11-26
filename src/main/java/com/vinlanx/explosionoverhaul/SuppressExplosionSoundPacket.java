package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public class SuppressExplosionSoundPacket implements CustomPacketPayload {
   public static final Type<SuppressExplosionSoundPacket> TYPE = new Type<>(
      Identifier.fromNamespaceAndPath("explosionoverhaul", "suppress_explosion_sound")
   );
   public static final StreamCodec<FriendlyByteBuf, SuppressExplosionSoundPacket> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> encode(msg, buf), SuppressExplosionSoundPacket::decode
   );
   private final float power;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public SuppressExplosionSoundPacket(float power) {
      this.power = power;
   }

   public static void encode(SuppressExplosionSoundPacket msg, FriendlyByteBuf buf) {
      buf.writeFloat(msg.power);
   }

   public static SuppressExplosionSoundPacket decode(FriendlyByteBuf buf) {
      return new SuppressExplosionSoundPacket(buf.readFloat());
   }

   public static void handle(SuppressExplosionSoundPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ClientDistExecutor.run(() -> ClientSoundHandler.setSuppressVanillaExplosionSound(true, 10)));
      ctx.get().setPacketHandled(true);
   }

   public float getPower() {
      return this.power;
   }
}

