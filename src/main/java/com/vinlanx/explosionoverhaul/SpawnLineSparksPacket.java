package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.ClientEffects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class SpawnLineSparksPacket implements CustomPacketPayload {
   public static final Type<SpawnLineSparksPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "spawn_line_sparks"));
   public static final StreamCodec<FriendlyByteBuf, SpawnLineSparksPacket> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> encode(msg, buf), SpawnLineSparksPacket::decode
   );
   private final Vec3 position;
   private final float power;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public SpawnLineSparksPacket(Vec3 position, float power) {
      this.position = position;
      this.power = power;
   }

   public static void encode(SpawnLineSparksPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.position.x);
      buf.writeDouble(msg.position.y);
      buf.writeDouble(msg.position.z);
      buf.writeFloat(msg.power);
   }

   public static SpawnLineSparksPacket decode(FriendlyByteBuf buf) {
      return new SpawnLineSparksPacket(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat());
   }

   public static void handle(SpawnLineSparksPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ClientDistExecutor.run(() -> ClientEffects.triggerLineSparks(msg.position, msg.power)));
      ctx.get().setPacketHandled(true);
   }
}

