package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.ClientEffects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class ExplosionVisualsPacket implements CustomPacketPayload {
   public static final Type<ExplosionVisualsPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "explosion_visuals"));
   public static final StreamCodec<FriendlyByteBuf, ExplosionVisualsPacket> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> encode(msg, buf), ExplosionVisualsPacket::decode
   );
   private final Vec3 position;
   private final float power;

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public ExplosionVisualsPacket(Vec3 position, float power) {
      this.position = position;
      this.power = power;
   }

   public static void encode(ExplosionVisualsPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.position.x);
      buf.writeDouble(msg.position.y);
      buf.writeDouble(msg.position.z);
      buf.writeFloat(msg.power);
   }

   public static ExplosionVisualsPacket decode(FriendlyByteBuf buf) {
      return new ExplosionVisualsPacket(new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()), buf.readFloat());
   }

   public static void handle(ExplosionVisualsPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ClientDistExecutor.run(() -> ClientEffects.triggerRealisticExplosion(msg.position, msg.power)));
      ctx.get().setPacketHandled(true);
   }

   public Vec3 getPosition() {
      return this.position;
   }

   public float getPower() {
      return this.power;
   }
}
