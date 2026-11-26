package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class SpawnCustomGlowPacket implements CustomPacketPayload {
   public static final Type<SpawnCustomGlowPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "spawn_custom_glow"));
   public static final StreamCodec<FriendlyByteBuf, SpawnCustomGlowPacket> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> encode(msg, buf), SpawnCustomGlowPacket::decode
   );
   private final Vec3 pos;
   private final Vec3 motion;
   private final int zone;
   private final float power;
   private final float scale;
   private final float centerY;
   private final float maxRadius;
   private final float heightPercent;

   @Override
   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public SpawnCustomGlowPacket(Vec3 pos, Vec3 motion, int zone, float power, float scale, float centerY, float maxRadius, float heightPercent) {
      this.pos = pos;
      this.motion = motion;
      this.zone = zone;
      this.power = power;
      this.scale = scale;
      this.centerY = centerY;
      this.maxRadius = maxRadius;
      this.heightPercent = heightPercent;
   }

   public static void encode(SpawnCustomGlowPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.pos.x);
      buf.writeDouble(msg.pos.y);
      buf.writeDouble(msg.pos.z);
      buf.writeDouble(msg.motion.x);
      buf.writeDouble(msg.motion.y);
      buf.writeDouble(msg.motion.z);
      buf.writeInt(msg.zone);
      buf.writeFloat(msg.power);
      buf.writeFloat(msg.scale);
      buf.writeFloat(msg.centerY);
      buf.writeFloat(msg.maxRadius);
      buf.writeFloat(msg.heightPercent);
   }

   public static SpawnCustomGlowPacket decode(FriendlyByteBuf buf) {
      return new SpawnCustomGlowPacket(
         new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
         new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
         buf.readInt(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readFloat()
      );
   }

   public static void handle(SpawnCustomGlowPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ClientDistExecutor.run(() -> ClientHandler.handlePacket(msg)));
      ctx.get().setPacketHandled(true);
   }

   private static class ClientHandler {
      public static void handlePacket(SpawnCustomGlowPacket msg) {
         ClientLevel level = Minecraft.getInstance().level;
         if (level != null) {
            CustomGlowParticleOptions options = new CustomGlowParticleOptions(msg.zone, msg.power, msg.scale, 0, msg.centerY, msg.maxRadius, msg.heightPercent);
            level.addParticle(options, msg.pos.x, msg.pos.y, msg.pos.z, msg.motion.x, msg.motion.y, msg.motion.z);
         }
      }
   }
}
