package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.ClientEffects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class SpawnShockwavePacket implements CustomPacketPayload {
   public static final Type<SpawnShockwavePacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "spawn_shockwave"));
   public static final StreamCodec<FriendlyByteBuf, SpawnShockwavePacket> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> encode(msg, buf), SpawnShockwavePacket::decode
   );
   private final Vec3 position;
   private final float power;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public SpawnShockwavePacket(Vec3 position, float power) {
      this.position = position;
      this.power = power;
   }

   public static void encode(SpawnShockwavePacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.position.x);
      buf.writeDouble(msg.position.y);
      buf.writeDouble(msg.position.z);
      buf.writeFloat(msg.power);
   }

   public static SpawnShockwavePacket decode(FriendlyByteBuf buf) {
      return new SpawnShockwavePacket(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat());
   }

   public static void handle(SpawnShockwavePacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ClientDistExecutor.run(() -> ClientEffects.triggerShockwave(msg.position, msg.power)));
      ctx.get().setPacketHandled(true);
   }
}

