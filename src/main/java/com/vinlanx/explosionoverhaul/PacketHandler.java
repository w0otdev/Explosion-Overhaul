package com.vinlanx.explosionoverhaul;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

public class PacketHandler {
   public static final PacketHandler INSTANCE = new PacketHandler();
   private static volatile MinecraftServer currentServer;
   private static boolean registeredTypes = false;

   public static void setServer(MinecraftServer server) {
      currentServer = server;
   }

   public static void register() {
      if (registeredTypes) {
         return;
      }
      registeredTypes = true;

      // Server -> Client payloads
      PayloadTypeRegistry.clientboundPlay().register(CameraShakePacket.TYPE, CameraShakePacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(ExplosionVisualsPacket.TYPE, ExplosionVisualsPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SpawnCustomGlowPacket.TYPE, SpawnCustomGlowPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(PlayTrackedSoundPacket.TYPE, PlayTrackedSoundPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SuppressExplosionSoundPacket.TYPE, SuppressExplosionSoundPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(StartConcussionPacket.TYPE, StartConcussionPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SpawnShockwavePacket.TYPE, SpawnShockwavePacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SpawnDustCloudPacket.TYPE, SpawnDustCloudPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SpawnMistCloudPacket.TYPE, SpawnMistCloudPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SpawnAmbientCaveDustPacket.TYPE, SpawnAmbientCaveDustPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(SpawnLineSparksPacket.TYPE, SpawnLineSparksPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(FlashEffectPacket.TYPE, FlashEffectPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(LowPassTestPacket.TYPE, LowPassTestPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(BlurTestPacket.TYPE, BlurTestPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(CameraShakeConcussionPacket.TYPE, CameraShakeConcussionPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(OpenALTogglePacket.TYPE, OpenALTogglePacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(ScanProgressPacket.TYPE, ScanProgressPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(ScanPromptPacket.TYPE, ScanPromptPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(ScanInfoPacket.TYPE, ScanInfoPacket.STREAM_CODEC);
      PayloadTypeRegistry.clientboundPlay().register(ScanLoadPromptPacket.TYPE, ScanLoadPromptPacket.STREAM_CODEC);

      // Client -> Server payloads
      PayloadTypeRegistry.serverboundPlay().register(ScanControlPacket.TYPE, ScanControlPacket.STREAM_CODEC);
      PayloadTypeRegistry.serverboundPlay().register(ScanLoadControlPacket.TYPE, ScanLoadControlPacket.STREAM_CODEC);

      ServerPlayNetworking.registerGlobalReceiver(ScanControlPacket.TYPE, (payload, context) -> {
         Supplier<NetworkEvent.Context> ctx = () -> new NetworkEvent.Context(context);
         ScanControlPacket.handle(payload, ctx);
      });
      ServerPlayNetworking.registerGlobalReceiver(ScanLoadControlPacket.TYPE, (payload, context) -> {
         Supplier<NetworkEvent.Context> ctx = () -> new NetworkEvent.Context(context);
         ScanLoadControlPacket.handle(payload, ctx);
      });
   }

   public static void registerClientReceivers() {
      ClientPlayNetworking.registerGlobalReceiver(CameraShakePacket.TYPE, (payload, context) ->
         CameraShakePacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(ExplosionVisualsPacket.TYPE, (payload, context) ->
         ExplosionVisualsPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(SpawnCustomGlowPacket.TYPE, (payload, context) ->
         SpawnCustomGlowPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(PlayTrackedSoundPacket.TYPE, (payload, context) ->
         PlayTrackedSoundPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(SuppressExplosionSoundPacket.TYPE, (payload, context) ->
         SuppressExplosionSoundPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(StartConcussionPacket.TYPE, (payload, context) ->
         StartConcussionPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(SpawnShockwavePacket.TYPE, (payload, context) ->
         SpawnShockwavePacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(SpawnDustCloudPacket.TYPE, (payload, context) ->
         SpawnDustCloudPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(SpawnMistCloudPacket.TYPE, (payload, context) ->
         SpawnMistCloudPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(SpawnAmbientCaveDustPacket.TYPE, (payload, context) ->
         SpawnAmbientCaveDustPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(SpawnLineSparksPacket.TYPE, (payload, context) ->
         SpawnLineSparksPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(FlashEffectPacket.TYPE, (payload, context) ->
         FlashEffectPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(LowPassTestPacket.TYPE, (payload, context) ->
         LowPassTestPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(BlurTestPacket.TYPE, (payload, context) ->
         BlurTestPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(CameraShakeConcussionPacket.TYPE, (payload, context) ->
         CameraShakeConcussionPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(OpenALTogglePacket.TYPE, (payload, context) ->
         OpenALTogglePacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(ScanProgressPacket.TYPE, (payload, context) ->
         payload.handle(() -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(ScanPromptPacket.TYPE, (payload, context) ->
         ScanPromptPacket.handle(payload, () -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(ScanInfoPacket.TYPE, (payload, context) ->
         payload.handle(() -> new NetworkEvent.Context(context)));
      ClientPlayNetworking.registerGlobalReceiver(ScanLoadPromptPacket.TYPE, (payload, context) ->
         ScanLoadPromptPacket.handle(payload, () -> new NetworkEvent.Context(context)));
   }

   public void send(PacketHandler.PacketTarget target, CustomPacketPayload payload) {
      if (target instanceof PacketHandler.PlayerTarget playerTarget) {
         if (playerTarget.player != null && ServerPlayNetworking.canSend(playerTarget.player, payload.type())) {
            ServerPlayNetworking.send(playerTarget.player, payload);
         }
      } else if (target instanceof PacketHandler.AllTarget) {
         MinecraftServer server = currentServer;
         if (server != null) {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
               if (ServerPlayNetworking.canSend(player, payload.type())) {
                  ServerPlayNetworking.send(player, payload);
               }
            }
         }
      } else if (target instanceof PacketHandler.NearTarget nearTarget) {
         sendNear(nearTarget.targetPoint, payload);
      }
   }

   public void sendToServer(CustomPacketPayload payload) {
      if (ClientPlayNetworking.canSend(payload.type())) {
         ClientPlayNetworking.send(payload);
      }
   }

   public static PacketHandler.PacketTarget player(ServerPlayer player) {
      return new PacketHandler.PlayerTarget(player);
   }

   public static PacketHandler.PacketTarget all() {
      return PacketHandler.AllTarget.INSTANCE;
   }

   public static PacketHandler.PacketTarget near(PacketHandler.TargetPoint targetPoint) {
      return new PacketHandler.NearTarget(targetPoint);
   }

   private static void sendNear(PacketHandler.TargetPoint targetPoint, CustomPacketPayload payload) {
      MinecraftServer server = currentServer;
      if (server != null) {
         ServerLevel level = server.getLevel(targetPoint.dimension());
         if (level != null) {
            double maxDistanceSqr = targetPoint.range() * targetPoint.range();
            for (ServerPlayer player : level.players()) {
               if (player.distanceToSqr(targetPoint.x(), targetPoint.y(), targetPoint.z()) <= maxDistanceSqr
                  && ServerPlayNetworking.canSend(player, payload.type())) {
                  ServerPlayNetworking.send(player, payload);
               }
            }
         }
      }
   }

   private enum AllTarget implements PacketHandler.PacketTarget {
      INSTANCE;
   }

   private record NearTarget(PacketHandler.TargetPoint targetPoint) implements PacketHandler.PacketTarget {
   }

   public sealed interface PacketTarget permits PacketHandler.PlayerTarget, PacketHandler.AllTarget, PacketHandler.NearTarget {
   }

   private record PlayerTarget(ServerPlayer player) implements PacketHandler.PacketTarget {
   }

   public record TargetPoint(double x, double y, double z, double range, ResourceKey<Level> dimension) {
   }
}
