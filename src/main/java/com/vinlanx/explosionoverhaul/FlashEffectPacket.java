package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.ClientEffects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class FlashEffectPacket implements CustomPacketPayload {
   public static final Type<FlashEffectPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "flash_effect"));
   public static final StreamCodec<FriendlyByteBuf, FlashEffectPacket> STREAM_CODEC = StreamCodec.of((buf, msg) -> encode(msg, buf), FlashEffectPacket::decode);
   private final Vec3 explosionPos;
   private final float power;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public FlashEffectPacket(Vec3 explosionPos, float power) {
      this.explosionPos = explosionPos;
      this.power = power;
   }

   public static void encode(FlashEffectPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.explosionPos.x);
      buf.writeDouble(msg.explosionPos.y);
      buf.writeDouble(msg.explosionPos.z);
      buf.writeFloat(msg.power);
   }

   public static FlashEffectPacket decode(FriendlyByteBuf buf) {
      return new FlashEffectPacket(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat());
   }

   public static void handle(FlashEffectPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ClientDistExecutor.run(() -> ClientEffects.addFlashEffect(msg.explosionPos, msg.power)));
      ctx.get().setPacketHandled(true);
   }
}

