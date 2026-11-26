package com.vinlanx.explosionoverhaul;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public class ServerExplosionHandler {
   private static final ServerExplosionHandler INSTANCE = new ServerExplosionHandler();
   private final Random random = new Random();

   public static void handleExplosion(ServerLevel level, Explosion explosion) { INSTANCE.onExplosion(level, explosion); }

   public static void register() {}

   private void onExplosion(ServerLevel level, Explosion explosion) {
      String sourceId = "generic";
      Entity exploder = explosion.getDirectSourceEntity();
      if (exploder != null) {
         Identifier exploderId = BuiltInRegistries.ENTITY_TYPE.getKey(exploder.getType());
         if (exploderId != null) {
            sourceId = exploderId.toString();
         }

         if (exploderId != null && "createbigcannons".equals(exploderId.getNamespace()) && explosion.radius() <= 2.0F) {
            return;
         }
      }

      ExplosionOverhaul.ExplosionSourceMode mode = ExplosionOverhaul.getSourceMode(sourceId);
      if (mode != ExplosionOverhaul.ExplosionSourceMode.VANILLA) {
         Vec3 explosionPos = explosion.center();
         float power = explosion.radius();
         if (power >= 1.0F) {
            for (ServerPlayer player : level.players()) {
               if (player.connection != null) {
                  PacketHandler.INSTANCE.send(PacketHandler.player(player), new SuppressExplosionSoundPacket(power));
               }
            }
         }

         power = ExplosionClusterHandler.calculateClusteredPower(level, explosionPos, power);
         // Block breaking, crater deformation, glass breaking, lamp flicker, and dripstone falling are disabled.

         for (ServerPlayer player : level.players()) {
            if (player.connection != null) {
               double distance = player.position().distanceTo(explosionPos);
               BlockPos playerBlockPos = player.blockPosition();
               boolean playerInCave = isInNaturalCave(level, playerBlockPos);
               boolean playerInHouse = isInHouse(level, playerBlockPos, player.getEyePosition().y);
               BlockPos explosionOrigin = BlockPos.containing(explosionPos);
               BlockPos nearestSolidAbove = findNearestSolidUp(level, explosionOrigin, 50);
               boolean explosionIsInCaveLocation = nearestSolidAbove != null
                  ? isInNaturalCave(level, nearestSolidAbove)
                  : isInNaturalCave(level, explosionOrigin);
               boolean hasDirectLineOfSight = false;
               if (distance > 0.1 && distance <= 200.0) {
                  Vec3 playerEyePos = player.getEyePosition();
                  hasDirectLineOfSight = hasLineOfSight(level, playerEyePos, explosionPos, player);
               }

               if (distance <= 200.0) {
                  PacketHandler.INSTANCE
                     .send(PacketHandler.player(player), new StartConcussionPacket(power, distance, hasDirectLineOfSight, explosionIsInCaveLocation));
               }

               int dripstoneThreshold = 0;
               if (distance >= 500.0 && distance < 1000.0) {
                  dripstoneThreshold = 10;
               } else if (distance >= 1000.0 && distance < 5000.0) {
                  dripstoneThreshold = 25;
               } else if (distance >= 5000.0) {
                  dripstoneThreshold = 50;
               }

               // Dripstone falling disabled (no block modification).

               List<SoundEvent> soundPool = null;
               int closeSoundDistanceThreshold;
               if (level.dimension() == Level.NETHER) {
                  closeSoundDistanceThreshold = 100;
               } else if (level.dimension() == Level.END) {
                  closeSoundDistanceThreshold = 150;
               } else {
                  closeSoundDistanceThreshold = 50;
               }

               if (distance <= closeSoundDistanceThreshold) {
                  if (power <= 3.0F) {
                     soundPool = List.of(
                        ModSounds.EXPLODE_CLOSE_POWER_1_1.get(), ModSounds.EXPLODE_CLOSE_POWER_1_2.get(), ModSounds.EXPLODE_CLOSE_POWER_1_3.get()
                     );
                  } else if (power <= 6.0F) {
                     soundPool = List.of(
                        ModSounds.EXPLODE_CLOSE_POWER_2_1.get(), ModSounds.EXPLODE_CLOSE_POWER_2_2.get(), ModSounds.EXPLODE_CLOSE_POWER_2_3.get()
                     );
                  } else if (power <= 14.0F) {
                     soundPool = List.of(
                        ModSounds.EXPLODE_CLOSE_POWER_3_1.get(), ModSounds.EXPLODE_CLOSE_POWER_3_2.get(), ModSounds.EXPLODE_CLOSE_POWER_3_3.get()
                     );
                  } else if (power <= 30.0F) {
                     soundPool = List.of(
                        ModSounds.EXPLODE_CLOSE_POWER_4_1.get(), ModSounds.EXPLODE_CLOSE_POWER_4_2.get(), ModSounds.EXPLODE_CLOSE_POWER_4_3.get()
                     );
                  } else if (power <= 60.0F) {
                     soundPool = List.of(
                        ModSounds.EXPLODE_CLOSE_POWER_5_1.get(), ModSounds.EXPLODE_CLOSE_POWER_5_2.get(), ModSounds.EXPLODE_CLOSE_POWER_5_3.get()
                     );
                  } else if (power <= 99.0F) {
                     soundPool = List.of(
                        ModSounds.EXPLODE_CLOSE_POWER_6_1.get(), ModSounds.EXPLODE_CLOSE_POWER_6_2.get(), ModSounds.EXPLODE_CLOSE_POWER_6_3.get()
                     );
                  } else {
                     soundPool = List.of(
                        ModSounds.EXPLODE_CLOSE_POWER_7_1.get(), ModSounds.EXPLODE_CLOSE_POWER_7_2.get(), ModSounds.EXPLODE_CLOSE_POWER_7_3.get()
                     );
                  }
               } else {
                  if (hasDirectLineOfSight) {
                     if (playerInHouse) {
                        if (distance <= 500.0) {
                           soundPool = getSoundPoolForPower(
                              power,
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_1_1.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_1_2.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_1_3.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_2_1.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_2_2.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_2_3.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_3_1.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_3_2.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_3_3.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_4_1.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_4_2.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_4_3.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_5_1.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_5_2.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_5_3.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_6_1.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_6_2.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_6_3.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_7_1.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_7_2.get(),
                              ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_7_3.get()
                           );
                        } else if (distance <= 1000.0) {
                           soundPool = getSoundPoolForPower(
                              power,
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_1_1.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_1_2.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_1_3.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_2_1.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_2_2.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_2_3.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_3_1.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_3_2.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_3_3.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_4_1.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_4_2.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_4_3.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_5_1.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_5_2.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_5_3.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_6_1.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_6_2.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_6_3.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_7_1.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_7_2.get(),
                              ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_7_3.get()
                           );
                        } else if (distance <= 5000.0) {
                           soundPool = getSoundPoolForPower(
                              power,
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_1_1.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_1_2.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_1_3.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_2_1.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_2_2.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_2_3.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_3_1.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_3_2.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_3_3.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_4_1.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_4_2.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_4_3.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_5_1.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_5_2.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_5_3.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_6_1.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_6_2.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_6_3.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_7_1.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_7_2.get(),
                              ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_7_3.get()
                           );
                        }
                     } else if (distance <= 500.0) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_MEDIUM_POWER_1_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_1_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_1_3.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_2_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_2_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_2_3.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_3_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_3_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_3_3.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_4_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_4_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_4_3.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_5_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_5_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_5_3.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_6_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_6_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_6_3.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_7_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_7_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_7_3.get()
                        );
                     } else if (distance <= 1000.0) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_FAR_POWER_1_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_1_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_1_3.get(),
                           ModSounds.EXPLODE_FAR_POWER_2_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_2_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_2_3.get(),
                           ModSounds.EXPLODE_FAR_POWER_3_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_3_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_3_3.get(),
                           ModSounds.EXPLODE_FAR_POWER_4_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_4_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_4_3.get(),
                           ModSounds.EXPLODE_FAR_POWER_5_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_5_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_5_3.get(),
                           ModSounds.EXPLODE_FAR_POWER_6_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_6_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_6_3.get(),
                           ModSounds.EXPLODE_FAR_POWER_7_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_7_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_7_3.get()
                        );
                     } else if (distance <= 5000.0) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_SUPERFAR_POWER_1_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_1_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_1_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_2_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_2_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_2_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_3_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_3_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_3_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_4_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_4_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_4_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_5_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_5_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_5_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_6_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_6_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_6_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_7_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_7_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_7_3.get()
                        );
                     }
                  } else if (distance <= 500.0) {
                     if (playerInHouse && explosionIsInCaveLocation) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_1_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_1_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_1_3.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_2_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_2_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_2_3.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_3_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_3_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_3_3.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_4_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_4_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_4_3.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_5_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_5_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_5_3.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_6_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_6_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_6_3.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_7_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_7_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_7_3.get()
                        );
                     } else if (playerInHouse) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_1_1.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_1_2.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_1_3.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_2_1.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_2_2.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_2_3.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_3_1.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_3_2.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_3_3.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_4_1.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_4_2.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_4_3.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_5_1.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_5_2.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_5_3.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_6_1.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_6_2.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_6_3.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_7_1.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_7_2.get(),
                           ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_7_3.get()
                        );
                     } else if (explosionIsInCaveLocation && !playerInCave) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_1_1.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_1_2.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_1_3.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_2_1.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_2_2.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_2_3.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_3_1.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_3_2.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_3_3.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_4_1.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_4_2.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_4_3.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_5_1.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_5_2.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_5_3.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_6_1.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_6_2.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_6_3.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_7_1.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_7_2.get(),
                           ModSounds.EXPLODE_MEDIUM_UNDERGROUND_POWER_7_3.get()
                        );
                     } else if (playerInCave) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_1_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_1_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_1_3.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_2_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_2_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_2_3.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_3_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_3_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_3_3.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_4_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_4_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_4_3.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_5_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_5_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_5_3.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_6_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_6_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_6_3.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_7_1.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_7_2.get(),
                           ModSounds.EXPLODE_MEDIUM_CAVE_POWER_7_3.get()
                        );
                     } else {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_MEDIUM_POWER_1_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_1_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_1_3.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_2_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_2_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_2_3.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_3_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_3_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_3_3.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_4_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_4_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_4_3.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_5_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_5_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_5_3.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_6_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_6_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_6_3.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_7_1.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_7_2.get(),
                           ModSounds.EXPLODE_MEDIUM_POWER_7_3.get()
                        );
                     }
                  } else if (distance <= 1000.0) {
                     if (playerInHouse && explosionIsInCaveLocation) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_1_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_1_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_1_3.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_2_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_2_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_2_3.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_3_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_3_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_3_3.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_4_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_4_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_4_3.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_5_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_5_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_5_3.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_6_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_6_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_6_3.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_7_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_7_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_7_3.get()
                        );
                     } else if (playerInHouse) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_1_1.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_1_2.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_1_3.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_2_1.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_2_2.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_2_3.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_3_1.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_3_2.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_3_3.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_4_1.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_4_2.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_4_3.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_5_1.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_5_2.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_5_3.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_6_1.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_6_2.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_6_3.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_7_1.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_7_2.get(),
                           ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_7_3.get()
                        );
                     } else if (explosionIsInCaveLocation && !playerInCave) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_1_1.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_1_2.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_1_3.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_2_1.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_2_2.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_2_3.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_3_1.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_3_2.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_3_3.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_4_1.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_4_2.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_4_3.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_5_1.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_5_2.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_5_3.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_6_1.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_6_2.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_6_3.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_7_1.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_7_2.get(),
                           ModSounds.EXPLODE_FAR_UNDERGROUND_POWER_7_3.get()
                        );
                     } else if (playerInCave) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_FAR_CAVE_POWER_1_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_1_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_1_3.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_2_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_2_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_2_3.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_3_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_3_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_3_3.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_4_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_4_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_4_3.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_5_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_5_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_5_3.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_6_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_6_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_6_3.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_7_1.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_7_2.get(),
                           ModSounds.EXPLODE_FAR_CAVE_POWER_7_3.get()
                        );
                     } else {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_FAR_POWER_1_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_1_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_1_3.get(),
                           ModSounds.EXPLODE_FAR_POWER_2_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_2_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_2_3.get(),
                           ModSounds.EXPLODE_FAR_POWER_3_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_3_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_3_3.get(),
                           ModSounds.EXPLODE_FAR_POWER_4_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_4_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_4_3.get(),
                           ModSounds.EXPLODE_FAR_POWER_5_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_5_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_5_3.get(),
                           ModSounds.EXPLODE_FAR_POWER_6_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_6_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_6_3.get(),
                           ModSounds.EXPLODE_FAR_POWER_7_1.get(),
                           ModSounds.EXPLODE_FAR_POWER_7_2.get(),
                           ModSounds.EXPLODE_FAR_POWER_7_3.get()
                        );
                     }
                  } else if (distance <= 5000.0) {
                     if (playerInHouse && explosionIsInCaveLocation) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_1_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_1_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_1_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_2_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_2_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_2_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_3_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_3_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_3_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_4_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_4_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_4_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_5_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_5_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_5_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_6_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_6_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_6_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_7_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_7_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_7_3.get()
                        );
                     } else if (playerInHouse) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_1_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_1_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_1_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_2_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_2_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_2_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_3_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_3_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_3_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_4_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_4_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_4_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_5_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_5_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_5_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_6_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_6_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_6_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_7_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_7_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_7_3.get()
                        );
                     } else if (explosionIsInCaveLocation && !playerInCave) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_1_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_1_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_1_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_2_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_2_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_2_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_3_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_3_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_3_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_4_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_4_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_4_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_5_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_5_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_5_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_6_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_6_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_6_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_7_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_7_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_UNDERGROUND_POWER_7_3.get()
                        );
                     } else if (playerInCave) {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_1_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_1_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_1_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_2_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_2_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_2_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_3_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_3_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_3_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_4_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_4_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_4_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_5_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_5_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_5_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_6_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_6_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_6_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_7_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_7_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_7_3.get()
                        );
                     } else {
                        soundPool = getSoundPoolForPower(
                           power,
                           ModSounds.EXPLODE_SUPERFAR_POWER_1_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_1_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_1_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_2_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_2_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_2_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_3_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_3_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_3_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_4_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_4_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_4_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_5_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_5_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_5_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_6_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_6_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_6_3.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_7_1.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_7_2.get(),
                           ModSounds.EXPLODE_SUPERFAR_POWER_7_3.get()
                        );
                     }
                  }

                  if (soundPool == null && (!(distance > 5000.0) || !(distance <= 6000.0) || !(power > 60.0F)) && distance > 5000.0) {
                     continue;
                  }
               }

               double speedOfSound;
               long delayTicksEffect;
               if (!(Boolean)Config.COMMON.enableAdvancedSoundSpeed.get()) {
                  speedOfSound = 343.0;
                  delayTicksEffect = (long)(distance / (speedOfSound / 20.0));
               } else {
                  if (distance <= 20.0) {
                     speedOfSound = 40.0;
                  } else if (distance <= 40.0) {
                     speedOfSound = 40.0;
                  } else if (distance <= 80.0) {
                     speedOfSound = 80.0;
                  } else if (distance <= 160.0) {
                     speedOfSound = 66.7;
                  } else if (distance <= 240.0) {
                     speedOfSound = 266.7;
                  } else {
                     speedOfSound = 343.0;
                  }

                  double speedPerTick = speedOfSound / 20.0;
                  if (distance <= 240.0) {
                     delayTicksEffect = (long)(distance / speedPerTick);
                  } else {
                     delayTicksEffect = (long)(distance / 17.15);
                  }
               }

               if (soundPool != null && !soundPool.isEmpty()) {
                  SoundEvent sound = soundPool.get(this.random.nextInt(soundPool.size()));
                  float pitch = 0.95F + this.random.nextFloat() * 0.1F;
                  float volume = Math.min(power * 10.0F, 90.0F);
                  boolean useAmbientSound = !hasDirectLineOfSight && (playerInCave || explosionIsInCaveLocation);
                  if (distance <= closeSoundDistanceThreshold) {
                     ExplosionOverhaul.addDelayedSound(
                        player,
                        sound,
                        SoundSource.BLOCKS,
                        (float)explosionPos.x,
                        (float)explosionPos.y,
                        (float)explosionPos.z,
                        volume,
                        pitch,
                        player.getRandom().nextLong(),
                        delayTicksEffect
                     );
                  } else if (useAmbientSound) {
                     ExplosionOverhaul.addDelayedSound(
                        player,
                        sound,
                        SoundSource.AMBIENT,
                        (float)player.getX(),
                        (float)player.getY(),
                        (float)player.getZ(),
                        volume,
                        pitch,
                        player.getRandom().nextLong(),
                        delayTicksEffect
                     );
                  } else {
                     Identifier soundId = BuiltInRegistries.SOUND_EVENT.getKey(sound);
                     if (soundId != null) {
                        PacketHandler.INSTANCE
                           .send(
                              PacketHandler.player(player), new PlayTrackedSoundPacket(explosionPos, soundId, volume, pitch, delayTicksEffect, playerInHouse)
                           );
                     }
                  }
               }

               float fireballPowerFraction = Mth.clamp(power, 1.0F, 100.0F) / 100.0F;
               float fireballRadius = Mth.lerp(fireballPowerFraction, 3.0F, 40.0F);
               float normalizedPowerSqrt = Mth.inverseLerp((float)Math.sqrt(power), (float)Math.sqrt(5.0), (float)Math.sqrt(100.0));
               float shockwaveMultiplier = Mth.lerp(normalizedPowerSqrt, 2.0F, 8.0F);
               float maxShockwaveRadius = fireballRadius * shockwaveMultiplier * 3.0F;
               maxShockwaveRadius *= 4.0F;
               if (distance <= maxShockwaveRadius) {
                  ServerExplosionHandler.CameraShakeProfile closeProfile = this.determineCameraShakeProfile(
                     power, 0.0, playerInCave, closeSoundDistanceThreshold, level
                  );
                  float baseIntensity = closeProfile.intensity;
                  int durationTicks = closeProfile.durationTicks;
                  float basePush = closeProfile.pushIntensity;
                  float sendIntensity;
                  if (distance <= 10.0) {
                     sendIntensity = baseIntensity;
                  } else {
                     float t = 1.0F - Mth.clamp((float)(distance / maxShockwaveRadius), 0.0F, 1.0F);
                     float atten = t * t;
                     sendIntensity = baseIntensity * atten;
                  }

                  if (sendIntensity > 0.01F && durationTicks > 0) {
                     int delayTicks = (int)Math.max(0L, Math.round(distance / speedOfSound));
                     PacketHandler.INSTANCE.send(PacketHandler.player(player), new CameraShakePacket(sendIntensity, durationTicks, basePush, delayTicks));
                  }
               }

               float lampFlickerPowerThreshold;
               if (distance > 1000.0 && distance <= 5000.0) {
                  lampFlickerPowerThreshold = 31.0F;
               } else if (distance > 500.0 && distance <= 1000.0) {
                  lampFlickerPowerThreshold = 20.0F;
               } else if (distance > closeSoundDistanceThreshold && distance <= 500.0) {
                  lampFlickerPowerThreshold = 10.0F;
               } else if (distance <= closeSoundDistanceThreshold) {
                  lampFlickerPowerThreshold = 4.0F;
               } else {
                  lampFlickerPowerThreshold = Float.MAX_VALUE;
               }

               PacketHandler.INSTANCE.send(PacketHandler.player(player), new ExplosionVisualsPacket(explosionPos, power));
               PacketHandler.INSTANCE.send(PacketHandler.player(player), new FlashEffectPacket(explosionPos, power));
               if (power >= lampFlickerPowerThreshold) {
                  // Lamp flicker disabled (no block modification).
                  // Dripstone falling disabled (no block modification).
               }

               if (power >= 5.0F) {
                  PacketHandler.INSTANCE.send(PacketHandler.player(player), new SpawnShockwavePacket(explosionPos, power));
               }

               if (power >= 5.0F) {
                  PacketHandler.INSTANCE.send(PacketHandler.player(player), new SpawnDustCloudPacket(explosionPos, power));
               }

               if (power >= 5.0F) {
                  PacketHandler.INSTANCE.send(PacketHandler.player(player), new SpawnMistCloudPacket(explosionPos, power));
               }

               if (playerInCave) {
                  ExplosionOverhaul.CaveEffects.spawnFallingBlocksAndDust(level, explosionPos, player, power, delayTicksEffect);
               }
            }
         }

         if (power >= 2.0F) {
            SpawnLineSparksPacket packet = new SpawnLineSparksPacket(explosionPos, power);
            PacketHandler.TargetPoint targetPoint = new PacketHandler.TargetPoint(
               explosionPos.x(), explosionPos.y(), explosionPos.z(), 700.0, level.dimension()
            );
            PacketHandler.INSTANCE.send(PacketHandler.near(targetPoint), packet);
         }
      }
   }

   private ServerExplosionHandler.CameraShakeProfile determineCameraShakeProfile(
      float power, double distance, boolean playerInCave, int actualCloseDistance, ServerLevel level
   ) {
      float intensity = 0.0F;
      int baseDuration = 20;
      float pushIntensity = 0.0F;
      int baseMediumDistance = 500;
      int baseFarDistance = 1000;
      int baseSuperFarDistance = 5000;
      int mediumDistance = Math.round(2000.0F);
      int farDistance = Math.round(4000.0F);
      int superFarDistance = Math.round(20000.0F);
      int scaledCloseDistance = Math.round(actualCloseDistance * 4.0F);
      int powerCategory;
      if (power <= 3.0F) {
         powerCategory = 1;
      } else if (power <= 6.0F) {
         powerCategory = 2;
      } else if (power <= 14.0F) {
         powerCategory = 3;
      } else if (power <= 30.0F) {
         powerCategory = 4;
      } else if (power <= 60.0F) {
         powerCategory = 5;
      } else if (power <= 99.0F) {
         powerCategory = 6;
      } else {
         powerCategory = 7;
      }

      int shakeLevel = 0;
      if (distance <= scaledCloseDistance) {
         if (powerCategory == 1) {
            shakeLevel = 2;
            baseDuration = 15;
         } else if (powerCategory == 2) {
            shakeLevel = 3;
            baseDuration = 20;
         } else if (powerCategory == 3) {
            shakeLevel = 3;
            baseDuration = 25;
         } else if (powerCategory == 4) {
            shakeLevel = 4;
            baseDuration = 30;
         } else if (powerCategory == 5) {
            shakeLevel = 4;
            baseDuration = 35;
         } else if (powerCategory == 6) {
            shakeLevel = 5;
            baseDuration = 40;
         } else if (powerCategory >= 7) {
            shakeLevel = 5;
            baseDuration = 50;
         }
      } else if (distance <= mediumDistance) {
         if (powerCategory == 1) {
            shakeLevel = 2;
            baseDuration = 10;
         } else if (powerCategory == 2) {
            shakeLevel = 2;
            baseDuration = 15;
         } else if (powerCategory == 3) {
            shakeLevel = 2;
            baseDuration = 20;
         } else if (powerCategory == 4) {
            shakeLevel = 3;
            baseDuration = 20;
         } else if (powerCategory == 5) {
            shakeLevel = 3;
            baseDuration = 25;
         } else if (powerCategory == 6) {
            shakeLevel = 4;
            baseDuration = 30;
         } else if (powerCategory >= 7) {
            shakeLevel = 4;
            baseDuration = 35;
         }
      } else if (distance <= farDistance) {
         if (powerCategory == 4) {
            shakeLevel = 2;
            baseDuration = 10;
         } else if (powerCategory == 5) {
            shakeLevel = 2;
            baseDuration = 15;
         } else if (powerCategory == 6) {
            shakeLevel = 3;
            baseDuration = 20;
         } else if (powerCategory >= 7) {
            shakeLevel = 3;
            baseDuration = 25;
         }
      } else if (distance <= superFarDistance) {
         if (powerCategory == 5) {
            shakeLevel = 1;
            baseDuration = 10;
         } else if (powerCategory == 6) {
            shakeLevel = 2;
            baseDuration = 15;
         } else if (powerCategory >= 7) {
            shakeLevel = 3;
            baseDuration = 20;
         }
      }

      switch (shakeLevel) {
         case 1:
            intensity = 0.3F;
            break;
         case 2:
            intensity = 0.9F;
            break;
         case 3:
            intensity = 2.0F;
            break;
         case 4:
            intensity = 3.25F;
            break;
         case 5:
            intensity = 4.5F;
            break;
         default:
            intensity = 0.0F;
            baseDuration = 0;
      }

      if (playerInCave && intensity > 0.0F) {
         if (shakeLevel >= 2) {
            float basePush = 0.06F + shakeLevel * 0.03F;
            pushIntensity = Math.min(basePush * (power / 6.0F), 0.45F);
            pushIntensity = Math.max(0.06F, pushIntensity);
         }

         if (distance > 10.0) {
            float attenMax = superFarDistance;
            if (attenMax <= 0.0F) {
               attenMax = 1.0F;
            }

            float atten = 1.0F - Mth.clamp((float)distance / attenMax, 0.0F, 1.0F);
            intensity *= atten;
            pushIntensity *= atten;
         }
      }

      if (intensity > 0.01F && baseDuration < 5) {
         baseDuration = 5;
      }

      if (intensity < 0.01F) {
         intensity = 0.0F;
         baseDuration = 0;
         pushIntensity = 0.0F;
      }

      return new ServerExplosionHandler.CameraShakeProfile(intensity, baseDuration, pushIntensity);
   }

   public static List<SoundEvent> getSoundPoolForPower(float power, SoundEvent... sounds) {
      if (sounds.length != 21) {
         ExplosionOverhaul.LOGGER.error("Expected 21 sounds for power-based selection, but got " + sounds.length + ". Returning fallback.");
         return sounds.length >= 3 ? List.of(sounds[0], sounds[1], sounds[2]) : List.of();
      } else if (power <= 3.0F) {
         return List.of(sounds[0], sounds[1], sounds[2]);
      } else if (power <= 6.0F) {
         return List.of(sounds[3], sounds[4], sounds[5]);
      } else if (power <= 14.0F) {
         return List.of(sounds[6], sounds[7], sounds[8]);
      } else if (power <= 30.0F) {
         return List.of(sounds[9], sounds[10], sounds[11]);
      } else if (power <= 60.0F) {
         return List.of(sounds[12], sounds[13], sounds[14]);
      } else {
         return power <= 99.0F ? List.of(sounds[15], sounds[16], sounds[17]) : List.of(sounds[18], sounds[19], sounds[20]);
      }
   }

   public static boolean isInNaturalCave(ServerLevel level, BlockPos origin) {
      if (level.dimension() == Level.END) {
         return false;
      }

      boolean isBedrockLevel = origin.getY() < level.getMinY() + 5;
      if (isBedrockLevel && !level.canSeeSky(origin)) {
         return true;
      }

      boolean isBelowY60 = origin.getY() < 60;
      if (isBelowY60 && !level.canSeeSky(origin)) {
         return true;
      }

      int radius = 4;

      for (int dy = 0; dy <= 55; dy++) {
         BlockPos upPos = origin.above(dy);
         if (level.isLoaded(upPos) && level.canSeeSky(upPos)) {
            return false;
         }
      }

      BlockPos[] corners = new BlockPos[]{
         origin.offset(radius, 0, radius), origin.offset(radius, 0, -radius), origin.offset(-radius, 0, radius), origin.offset(-radius, 0, -radius)
      };

      for (BlockPos corner : corners) {
         for (int dy = 0; dy <= 55; dy++) {
            BlockPos p = corner.above(dy);
            if (level.isLoaded(p) && level.canSeeSky(p)) {
               return false;
            }
         }
      }

      int stoneCount = 0;
      int solidCount = 0;
      boolean skySeenInVicinity = false;
      int checkedBlocks = 0;
      List<Block> caveStoneBlocks = List.of(
         Blocks.STONE,
         Blocks.COBBLESTONE,
         Blocks.MOSSY_COBBLESTONE,
         Blocks.DEEPSLATE,
         Blocks.COBBLED_DEEPSLATE,
         Blocks.ANDESITE,
         Blocks.DIORITE,
         Blocks.GRANITE,
         Blocks.TUFF,
         Blocks.NETHERRACK,
         Blocks.BLACKSTONE,
         Blocks.BASALT,
         Blocks.SOUL_SAND,
         Blocks.SOUL_SOIL
      );

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dy = -radius; dy <= radius; dy++) {
            for (int dz = -radius; dz <= radius; dz++) {
               BlockPos checkPos = origin.offset(dx, dy, dz);
               if (level.isLoaded(checkPos)) {
                  checkedBlocks++;
                  BlockState state = level.getBlockState(checkPos);
                  if (state.isSolid()) {
                     solidCount++;
                     if (caveStoneBlocks.contains(state.getBlock())) {
                        stoneCount++;
                     }
                  } else if (level.canSeeSky(checkPos)) {
                     return false;
                  }
               }
            }
         }
      }

      return checkedBlocks == 0 ? false : false;
   }

   public static boolean isInHouse(ServerLevel level, BlockPos origin, double playerEyeY) {
      if (level.dimension() == Level.END) {
         return false;
      }

      if (level.canSeeSky(origin)) {
         return false;
      }

      if (origin.getY() < level.getSeaLevel() - 10 && level.dimension() == Level.OVERWORLD) {
         return false;
      }

      int artificialBlockCount = 0;
      int functionalBlockCount = 0;
      boolean hasSolidRoofDirectlyAbove = false;
      int radius = 2;
      int checkedBlocks = 0;
      List<String> artificialKeywords = Arrays.asList(
         "planks",
         "log",
         "wood",
         "brick",
         "stone_brick",
         "glass",
         "wool",
         "terracotta",
         "concrete",
         "door",
         "fence",
         "stairs",
         "slab",
         "wall",
         "iron_block",
         "gold_block",
         "diamond_block",
         "emerald_block",
         "quartz_block",
         "purpur_block"
      );
      List<Block> specificArtificialBlocks = Arrays.asList(Blocks.COBBLESTONE, Blocks.MOSSY_COBBLESTONE);
      List<Block> functionalBlocks = Arrays.asList(
         Blocks.CRAFTING_TABLE,
         Blocks.FURNACE,
         Blocks.BLAST_FURNACE,
         Blocks.SMOKER,
         Blocks.CHEST,
         Blocks.TRAPPED_CHEST,
         Blocks.ENDER_CHEST,
         Blocks.BARREL,
         Blocks.ANVIL,
         Blocks.CHIPPED_ANVIL,
         Blocks.DAMAGED_ANVIL,
         Blocks.LECTERN,
         Blocks.CARTOGRAPHY_TABLE,
         Blocks.LOOM,
         Blocks.SMITHING_TABLE,
         Blocks.GRINDSTONE,
         Blocks.STONECUTTER,
         Blocks.BELL,
         Blocks.JUKEBOX,
         Blocks.BREWING_STAND
      );
      BlockPos headPos = BlockPos.containing(origin.getX(), playerEyeY, origin.getZ());
      if (level.getBlockState(headPos.above(1)).isSolid() && level.getBlockState(headPos.above(2)).isSolid()) {
         hasSolidRoofDirectlyAbove = true;
      }

      for (int dx = -radius; dx <= radius; dx++) {
         for (int dy = -radius; dy <= radius; dy++) {
            for (int dz = -radius; dz <= radius; dz++) {
               BlockPos checkPos = origin.offset(dx, dy, dz);
               if (level.isLoaded(checkPos)) {
                  checkedBlocks++;
                  BlockState state = level.getBlockState(checkPos);
                  Block block = state.getBlock();
                  Identifier registryName = BuiltInRegistries.BLOCK.getKey(block);
                  String name = registryName != null ? registryName.getPath() : "";
                  boolean isKeywordArtificial = artificialKeywords.stream().anyMatch(name::contains);
                  if (state.isSolid() && (isKeywordArtificial || specificArtificialBlocks.contains(block))) {
                     artificialBlockCount++;
                  }

                  if (state.is(BlockTags.BEDS) || functionalBlocks.contains(block)) {
                     functionalBlockCount++;
                  }
               }
            }
         }
      }

      if (checkedBlocks == 0) {
         return false;
      } else {
         double artificialRatio = (double)artificialBlockCount / checkedBlocks;
         if (hasSolidRoofDirectlyAbove && (artificialBlockCount > 3 || functionalBlockCount > 0)) {
            return true;
         } else {
            return artificialBlockCount > 7 && (functionalBlockCount > 0 || artificialRatio > 0.35) ? true : artificialRatio > 0.2 && artificialBlockCount > 5;
         }
      }
   }

   public static boolean hasLineOfSight(ServerLevel level, Vec3 startPos, Vec3 endPos, Entity entityContext) {
      if (startPos.equals(endPos)) {
         return true;
      }

      ClipContext clipContext = new ClipContext(startPos, endPos, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, entityContext);
      BlockHitResult hitResult = level.clip(clipContext);
      return hitResult.getType() == Type.MISS;
   }

   public static BlockPos findNearestSolidUp(ServerLevel level, BlockPos origin, int maxUp) {
      for (int dy = 0; dy <= maxUp; dy++) {
         BlockPos p = origin.above(dy);
         if (level.isLoaded(p)) {
            BlockState s = level.getBlockState(p);
            if (s.isSolid()) {
               return p;
            }
         }
      }

      return null;
   }

   public static List<SoundEvent> getSoundPool(Level level, float power, double distance, boolean playerInHouse, boolean explosionIsInCaveLocation) {
      int closeSoundDistanceThreshold;
      if (level.dimension() == Level.NETHER) {
         closeSoundDistanceThreshold = 100;
      } else if (level.dimension() == Level.END) {
         closeSoundDistanceThreshold = 150;
      } else {
         closeSoundDistanceThreshold = 50;
      }

      if (distance <= closeSoundDistanceThreshold) {
         if (power <= 3.0F) {
            return List.of(ModSounds.EXPLODE_CLOSE_POWER_1_1.get(), ModSounds.EXPLODE_CLOSE_POWER_1_2.get(), ModSounds.EXPLODE_CLOSE_POWER_1_3.get());
         } else if (power <= 6.0F) {
            return List.of(ModSounds.EXPLODE_CLOSE_POWER_2_1.get(), ModSounds.EXPLODE_CLOSE_POWER_2_2.get(), ModSounds.EXPLODE_CLOSE_POWER_2_3.get());
         } else if (power <= 14.0F) {
            return List.of(ModSounds.EXPLODE_CLOSE_POWER_3_1.get(), ModSounds.EXPLODE_CLOSE_POWER_3_2.get(), ModSounds.EXPLODE_CLOSE_POWER_3_3.get());
         } else if (power <= 30.0F) {
            return List.of(ModSounds.EXPLODE_CLOSE_POWER_4_1.get(), ModSounds.EXPLODE_CLOSE_POWER_4_2.get(), ModSounds.EXPLODE_CLOSE_POWER_4_3.get());
         } else if (power <= 60.0F) {
            return List.of(ModSounds.EXPLODE_CLOSE_POWER_5_1.get(), ModSounds.EXPLODE_CLOSE_POWER_5_2.get(), ModSounds.EXPLODE_CLOSE_POWER_5_3.get());
         } else {
            return power <= 99.0F
               ? List.of(ModSounds.EXPLODE_CLOSE_POWER_6_1.get(), ModSounds.EXPLODE_CLOSE_POWER_6_2.get(), ModSounds.EXPLODE_CLOSE_POWER_6_3.get())
               : List.of(ModSounds.EXPLODE_CLOSE_POWER_7_1.get(), ModSounds.EXPLODE_CLOSE_POWER_7_2.get(), ModSounds.EXPLODE_CLOSE_POWER_7_3.get());
         }
      } else if (distance <= 500.0) {
         if (playerInHouse && explosionIsInCaveLocation) {
            return getSoundPoolForPower(
               power,
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_1_1.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_1_2.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_1_3.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_2_1.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_2_2.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_2_3.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_3_1.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_3_2.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_3_3.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_4_1.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_4_2.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_4_3.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_5_1.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_5_2.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_5_3.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_6_1.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_6_2.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_6_3.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_7_1.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_7_2.get(),
               ModSounds.EXPLODE_MEDIUM_CAVE_TO_HOUSE_POWER_7_3.get()
            );
         } else if (playerInHouse) {
            return getSoundPoolForPower(
               power,
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_1_1.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_1_2.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_1_3.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_2_1.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_2_2.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_2_3.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_3_1.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_3_2.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_3_3.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_4_1.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_4_2.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_4_3.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_5_1.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_5_2.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_5_3.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_6_1.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_6_2.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_6_3.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_7_1.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_7_2.get(),
               ModSounds.EXPLODE_MEDIUM_TO_HOUSE_POWER_7_3.get()
            );
         } else {
            return explosionIsInCaveLocation
               ? getSoundPoolForPower(
                  power,
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_1_1.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_1_2.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_1_3.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_2_1.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_2_2.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_2_3.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_3_1.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_3_2.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_3_3.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_4_1.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_4_2.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_4_3.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_5_1.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_5_2.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_5_3.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_6_1.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_6_2.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_6_3.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_7_1.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_7_2.get(),
                  ModSounds.EXPLODE_MEDIUM_CAVE_POWER_7_3.get()
               )
               : getSoundPoolForPower(
                  power,
                  ModSounds.EXPLODE_MEDIUM_POWER_1_1.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_1_2.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_1_3.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_2_1.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_2_2.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_2_3.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_3_1.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_3_2.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_3_3.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_4_1.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_4_2.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_4_3.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_5_1.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_5_2.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_5_3.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_6_1.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_6_2.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_6_3.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_7_1.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_7_2.get(),
                  ModSounds.EXPLODE_MEDIUM_POWER_7_3.get()
               );
         }
      } else if (distance <= 1000.0) {
         if (playerInHouse && explosionIsInCaveLocation) {
            return getSoundPoolForPower(
               power,
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_1_1.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_1_2.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_1_3.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_2_1.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_2_2.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_2_3.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_3_1.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_3_2.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_3_3.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_4_1.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_4_2.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_4_3.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_5_1.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_5_2.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_5_3.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_6_1.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_6_2.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_6_3.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_7_1.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_7_2.get(),
               ModSounds.EXPLODE_FAR_CAVE_TO_HOUSE_POWER_7_3.get()
            );
         } else if (playerInHouse) {
            return getSoundPoolForPower(
               power,
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_1_1.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_1_2.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_1_3.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_2_1.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_2_2.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_2_3.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_3_1.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_3_2.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_3_3.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_4_1.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_4_2.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_4_3.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_5_1.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_5_2.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_5_3.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_6_1.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_6_2.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_6_3.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_7_1.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_7_2.get(),
               ModSounds.EXPLODE_FAR_TO_HOUSE_POWER_7_3.get()
            );
         } else {
            return explosionIsInCaveLocation
               ? getSoundPoolForPower(
                  power,
                  ModSounds.EXPLODE_FAR_CAVE_POWER_1_1.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_1_2.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_1_3.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_2_1.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_2_2.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_2_3.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_3_1.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_3_2.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_3_3.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_4_1.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_4_2.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_4_3.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_5_1.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_5_2.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_5_3.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_6_1.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_6_2.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_6_3.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_7_1.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_7_2.get(),
                  ModSounds.EXPLODE_FAR_CAVE_POWER_7_3.get()
               )
               : getSoundPoolForPower(
                  power,
                  ModSounds.EXPLODE_FAR_POWER_1_1.get(),
                  ModSounds.EXPLODE_FAR_POWER_1_2.get(),
                  ModSounds.EXPLODE_FAR_POWER_1_3.get(),
                  ModSounds.EXPLODE_FAR_POWER_2_1.get(),
                  ModSounds.EXPLODE_FAR_POWER_2_2.get(),
                  ModSounds.EXPLODE_FAR_POWER_2_3.get(),
                  ModSounds.EXPLODE_FAR_POWER_3_1.get(),
                  ModSounds.EXPLODE_FAR_POWER_3_2.get(),
                  ModSounds.EXPLODE_FAR_POWER_3_3.get(),
                  ModSounds.EXPLODE_FAR_POWER_4_1.get(),
                  ModSounds.EXPLODE_FAR_POWER_4_2.get(),
                  ModSounds.EXPLODE_FAR_POWER_4_3.get(),
                  ModSounds.EXPLODE_FAR_POWER_5_1.get(),
                  ModSounds.EXPLODE_FAR_POWER_5_2.get(),
                  ModSounds.EXPLODE_FAR_POWER_5_3.get(),
                  ModSounds.EXPLODE_FAR_POWER_6_1.get(),
                  ModSounds.EXPLODE_FAR_POWER_6_2.get(),
                  ModSounds.EXPLODE_FAR_POWER_6_3.get(),
                  ModSounds.EXPLODE_FAR_POWER_7_1.get(),
                  ModSounds.EXPLODE_FAR_POWER_7_2.get(),
                  ModSounds.EXPLODE_FAR_POWER_7_3.get()
               );
         }
      } else if (distance <= 5001.0) {
         if (playerInHouse && explosionIsInCaveLocation) {
            return getSoundPoolForPower(
               power,
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_1_1.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_1_2.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_1_3.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_2_1.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_2_2.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_2_3.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_3_1.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_3_2.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_3_3.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_4_1.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_4_2.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_4_3.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_5_1.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_5_2.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_5_3.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_6_1.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_6_2.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_6_3.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_7_1.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_7_2.get(),
               ModSounds.EXPLODE_SUPERFAR_CAVE_TO_HOUSE_POWER_7_3.get()
            );
         } else if (playerInHouse) {
            return getSoundPoolForPower(
               power,
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_1_1.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_1_2.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_1_3.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_2_1.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_2_2.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_2_3.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_3_1.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_3_2.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_3_3.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_4_1.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_4_2.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_4_3.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_5_1.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_5_2.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_5_3.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_6_1.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_6_2.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_6_3.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_7_1.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_7_2.get(),
               ModSounds.EXPLODE_SUPERFAR_TO_HOUSE_POWER_7_3.get()
            );
         } else {
            return explosionIsInCaveLocation
               ? getSoundPoolForPower(
                  power,
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_1_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_1_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_1_3.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_2_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_2_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_2_3.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_3_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_3_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_3_3.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_4_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_4_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_4_3.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_5_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_5_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_5_3.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_6_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_6_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_6_3.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_7_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_7_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_CAVE_POWER_7_3.get()
               )
               : getSoundPoolForPower(
                  power,
                  ModSounds.EXPLODE_SUPERFAR_POWER_1_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_1_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_1_3.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_2_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_2_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_2_3.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_3_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_3_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_3_3.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_4_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_4_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_4_3.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_5_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_5_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_5_3.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_6_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_6_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_6_3.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_7_1.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_7_2.get(),
                  ModSounds.EXPLODE_SUPERFAR_POWER_7_3.get()
               );
         }
      } else {
         return null;
      }
   }

   public record CameraShakeProfile(float intensity, int durationTicks, float pushIntensity) {
   }
}

