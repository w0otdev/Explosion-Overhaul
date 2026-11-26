package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.ClientEffects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;

public class SpawnAmbientCaveDustPacket implements CustomPacketPayload {
   public static final Type<SpawnAmbientCaveDustPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "spawn_ambient_cave_dust"));
   public static final StreamCodec<FriendlyByteBuf, SpawnAmbientCaveDustPacket> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> encode(msg, buf), SpawnAmbientCaveDustPacket::decode
   );
   private final float power;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public SpawnAmbientCaveDustPacket(float power) {
      this.power = power;
   }

   public static void encode(SpawnAmbientCaveDustPacket msg, FriendlyByteBuf buf) {
      buf.writeFloat(msg.power);
   }

   public static SpawnAmbientCaveDustPacket decode(FriendlyByteBuf buf) {
      return new SpawnAmbientCaveDustPacket(buf.readFloat());
   }

   public static void handle(SpawnAmbientCaveDustPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ClientDistExecutor.run(() -> ClientEffects.triggerAmbientCaveDust(msg.power)));
      ctx.get().setPacketHandled(true);
   }
}

