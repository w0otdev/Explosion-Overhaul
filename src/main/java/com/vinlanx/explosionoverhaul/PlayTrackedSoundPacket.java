package com.vinlanx.explosionoverhaul;

import com.vinlanx.explosionoverhaul.client.ClientEffects;
import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

public class PlayTrackedSoundPacket implements CustomPacketPayload {
   public static final Type<PlayTrackedSoundPacket> TYPE = new Type<>(Identifier.fromNamespaceAndPath("explosionoverhaul", "play_tracked_sound"));
   public static final StreamCodec<FriendlyByteBuf, PlayTrackedSoundPacket> STREAM_CODEC = StreamCodec.of(
      (buf, msg) -> encode(msg, buf), PlayTrackedSoundPacket::decode
   );
   private final Vec3 explosionPos;
   private final Identifier soundId;
   private final float volume;
   private final float pitch;
   private final long delayTicks;
   private final boolean isPlayerInHouse;

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public PlayTrackedSoundPacket(Vec3 explosionPos, Identifier soundId, float volume, float pitch, long delayTicks, boolean isPlayerInHouse) {
      this.explosionPos = explosionPos;
      this.soundId = soundId;
      this.volume = volume;
      this.pitch = pitch;
      this.delayTicks = delayTicks;
      this.isPlayerInHouse = isPlayerInHouse;
   }

   public static void encode(PlayTrackedSoundPacket msg, FriendlyByteBuf buf) {
      buf.writeDouble(msg.explosionPos.x);
      buf.writeDouble(msg.explosionPos.y);
      buf.writeDouble(msg.explosionPos.z);
      buf.writeIdentifier(msg.soundId);
      buf.writeFloat(msg.volume);
      buf.writeFloat(msg.pitch);
      buf.writeVarLong(msg.delayTicks);
      buf.writeBoolean(msg.isPlayerInHouse);
   }

   public static PlayTrackedSoundPacket decode(FriendlyByteBuf buf) {
      return new PlayTrackedSoundPacket(
         new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble()),
         buf.readIdentifier(),
         buf.readFloat(),
         buf.readFloat(),
         buf.readVarLong(),
         buf.readBoolean()
      );
   }

   public static void handle(PlayTrackedSoundPacket msg, Supplier<NetworkEvent.Context> ctx) {
      ctx.get().enqueueWork(() -> ClientDistExecutor.run(() -> ClientEffects.addTrackedSound(msg)));
      ctx.get().setPacketHandled(true);
   }

   public Vec3 getExplosionPos() {
      return this.explosionPos;
   }

   public Identifier getSoundId() {
      return this.soundId;
   }

   public float getVolume() {
      return this.volume;
   }

   public float getPitch() {
      return this.pitch;
   }

   public long getDelayTicks() {
      return this.delayTicks;
   }

   public boolean isPlayerInHouse() {
      return this.isPlayerInHouse;
   }
}

