package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.ClientEffects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class SpawnMistCloudPacket implements CustomPacketPayload {
   public static final Type<SpawnMistCloudPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "spawn_mist_cloud"));
   public static final StreamCodec<FriendlyByteBuf, SpawnMistCloudPacket> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> encode(msg, buf), SpawnMistCloudPacket::decode
   );
   private final Vec3 position;
   private final float power;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public SpawnMistCloudPacket(Vec3 position, float power) {
      this.position = position;
      this.power = power;
   }

   public static void encode(SpawnMistCloudPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.position.x);
      buf.writeDouble(msg.position.y);
      buf.writeDouble(msg.position.z);
      buf.writeFloat(msg.power);
   }

   public static SpawnMistCloudPacket decode(FriendlyByteBuf buf) {
      return new SpawnMistCloudPacket(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat());
   }

   public static void handle(SpawnMistCloudPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ClientDistExecutor.run(() -> ClientEffects.triggerMistCloud(msg.position, msg.power)));
      ctx.get().setPacketHandled(true);
   }
}

