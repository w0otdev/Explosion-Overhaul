package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.ClientEffects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class SpawnDustCloudPacket implements CustomPacketPayload {
   public static final Type<SpawnDustCloudPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "spawn_dust_cloud"));
   public static final StreamCodec<FriendlyByteBuf, SpawnDustCloudPacket> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> encode(msg, buf), SpawnDustCloudPacket::decode
   );
   private final Vec3 position;
   private final float power;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public SpawnDustCloudPacket(Vec3 position, float power) {
      this.position = position;
      this.power = power;
   }

   public static void encode(SpawnDustCloudPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.position.x);
      buf.writeDouble(msg.position.y);
      buf.writeDouble(msg.position.z);
      buf.writeFloat(msg.power);
   }

   public static SpawnDustCloudPacket decode(FriendlyByteBuf buf) {
      return new SpawnDustCloudPacket(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat());
   }

   public static void handle(SpawnDustCloudPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ClientDistExecutor.run(() -> ClientEffects.triggerDustCloud(msg.position, msg.power)));
      ctx.get().setPacketHandled(true);
   }
}

