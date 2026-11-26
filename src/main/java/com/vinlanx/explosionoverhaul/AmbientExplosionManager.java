package com.vinlanx.explosionoverhaul;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class AmbientExplosionManager {
   private static final Map<UUID, AmbientExplosionManager.PlayerTimer> playerTimers = new HashMap<>();

   public static void onServerTick(ServerLevel level) {
      if (!(Boolean)Config.COMMON.ambient.enableAmbientExplosions.get()) {
         if (!playerTimers.isEmpty()) {
            playerTimers.clear();
         }
      } else {
         for (ServerPlayer player : level.players()) {
            AmbientExplosionManager.PlayerTimer timer = playerTimers.computeIfAbsent(
               player.getUUID(), id -> new AmbientExplosionManager.PlayerTimer(level.getRandom())
            );
            timer.tick(player);
         }
      }
   }

   public static void onPlayerLoggedIn(ServerPlayer player) {
      playerTimers.put(player.getUUID(), new AmbientExplosionManager.PlayerTimer(player.level().getServer().overworld().getRandom()));
   }

   public static void onPlayerLoggedOut(ServerPlayer player) {
      playerTimers.remove(player.getUUID());
   }

   private static ServerExplosionHandler.CameraShakeProfile determineCameraShakeProfile(float power, double distance, boolean playerInCave, ServerLevel level) {
      float intensity = 0.0F;
      int baseDuration = 20;
      float pushIntensity = 0.0F;
      int closeDistance = 50;
      int mediumDistance = 500;
      int farDistance = 1000;
      int superFarDistance = 5000;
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
      if (distance <= 50.0) {
         if (powerCategory >= 7) {
            shakeLevel = 5;
            baseDuration = 50;
         } else if (powerCategory == 6) {
            shakeLevel = 5;
            baseDuration = 40;
         } else if (powerCategory == 5) {
            shakeLevel = 4;
            baseDuration = 35;
         } else if (powerCategory == 4) {
            shakeLevel = 4;
            baseDuration = 30;
         } else if (powerCategory == 3) {
            shakeLevel = 3;
            baseDuration = 25;
         } else if (powerCategory == 2) {
            shakeLevel = 3;
            baseDuration = 20;
         } else if (powerCategory == 1) {
            shakeLevel = 2;
            baseDuration = 15;
         }
      } else if (distance <= 500.0) {
         if (powerCategory >= 7) {
            shakeLevel = 4;
            baseDuration = 35;
         } else if (powerCategory == 6) {
            shakeLevel = 4;
            baseDuration = 30;
         } else if (powerCategory == 5) {
            shakeLevel = 3;
            baseDuration = 25;
         } else if (powerCategory == 4) {
            shakeLevel = 3;
            baseDuration = 20;
         } else if (powerCategory <= 3) {
            shakeLevel = 2;
            baseDuration = 15;
         }
      } else if (distance <= 1000.0) {
         if (powerCategory >= 7) {
            shakeLevel = 3;
            baseDuration = 25;
         } else if (powerCategory == 6) {
            shakeLevel = 3;
            baseDuration = 20;
         } else if (powerCategory == 5) {
            shakeLevel = 2;
            baseDuration = 15;
         } else if (powerCategory == 4) {
            shakeLevel = 2;
            baseDuration = 10;
         }
      } else if (distance <= 5000.0) {
         if (powerCategory >= 7) {
            shakeLevel = 3;
            baseDuration = 20;
         } else if (powerCategory == 6) {
            shakeLevel = 2;
            baseDuration = 15;
         } else if (powerCategory == 5) {
            shakeLevel = 1;
            baseDuration = 10;
         }
      }

      switch (shakeLevel) {
         case 1:
            intensity = 0.06F;
            break;
         case 2:
            intensity = 0.18F;
            break;
         case 3:
            intensity = 0.4F;
            break;
         case 4:
            intensity = 0.65F;
            break;
         case 5:
            intensity = 0.9F;
            break;
         default:
            intensity = 0.0F;
            baseDuration = 0;
      }

      if (playerInCave && intensity > 0.0F && shakeLevel >= 2) {
         float basePush = 0.02F + shakeLevel * 0.015F;
         pushIntensity = Math.min(basePush * (power / 8.0F), 0.25F);
         pushIntensity = Math.max(0.04F, pushIntensity);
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

   private enum AmbientEventType {
      SINGLE,
      CHAIN_REACTION,
      SHELLING;
   }

   private record AmbientSoundData(float power, long delay, boolean isShellingShot) {
   }

   private static class PlayerTimer {
      private final RandomSource random;
      private int timeUntilNextEvent;

      PlayerTimer(RandomSource random) {
         this.random = random;
         this.resetTimer();
      }

      private void resetTimer() {
         int min = (Integer)Config.COMMON.ambient.minTimeBetweenExplosions.get();
         int max = (Integer)Config.COMMON.ambient.maxTimeBetweenExplosions.get();
         if (min >= max) {
            this.timeUntilNextEvent = min;
         } else {
            this.timeUntilNextEvent = this.random.nextInt(min, max);
         }
      }

      public void tick(ServerPlayer player) {
         if (this.timeUntilNextEvent-- <= 0) {
            this.generateAndPlayAmbientEventForPlayer(player);
            this.resetTimer();
         }
      }

      private void generateAndPlayAmbientEventForPlayer(ServerPlayer player) {
         Config.Common.Ambient.Scenarios scenarios = Config.COMMON.ambient.scenarios;
         int singleWeight = (Integer)scenarios.singleExplosionWeight.get();
         int chainWeight = (Integer)scenarios.chainReactionWeight.get();
         int shellingWeight = (Integer)scenarios.shellingWeight.get();
         int totalWeight = singleWeight + chainWeight + shellingWeight;
         if (totalWeight > 0) {
            int roll = this.random.nextInt(totalWeight);
            AmbientExplosionManager.AmbientEventType eventType;
            if ((roll = roll - singleWeight) < 0) {
               eventType = AmbientExplosionManager.AmbientEventType.SINGLE;
            } else if ((roll = roll - chainWeight) < 0) {
               eventType = AmbientExplosionManager.AmbientEventType.CHAIN_REACTION;
            } else {
               eventType = AmbientExplosionManager.AmbientEventType.SHELLING;
            }

            Vec3 eventPos = this.generateEventPosition(player);
            AmbientExplosionManager.SoundEnvironment chosenEnv = this.determineSoundEnvironment(player, eventPos);
            if (chosenEnv != null) {
               boolean playerInHouse = ServerExplosionHandler.isInHouse(player.level(), player.blockPosition(), player.getEyePosition().y);
               BlockPos dripstoneCenter = player.blockPosition();
               int explosionPower = (int)Math.ceil(this.generatePower());
               // Dripstone falling disabled (no block modification).
               List<AmbientExplosionManager.AmbientSoundData> soundsToPlay = new ArrayList<>();
               switch (eventType) {
                  case SINGLE:
                     float power = this.generatePower();
                     if (power > 0.0F) {
                        soundsToPlay.add(new AmbientExplosionManager.AmbientSoundData(power, 0L, false));
                     }
                     break;
                  case CHAIN_REACTION:
                     int minShots = (Integer)scenarios.minChainReactionShots.get();
                     int maxShots = (Integer)scenarios.maxChainReactionShots.get();
                     int shotCount = minShots >= maxShots ? minShots : this.random.nextInt(minShots, maxShots + 1);
                     long cumulativeDelay = 0L;

                     for (int i = 0; i < shotCount; i++) {
                        float progress = shotCount > 1 ? (float)i / (shotCount - 1) : 1.0F;
                        float powerx = Mth.lerp(progress * progress, 1.0F, 40.0F) + this.random.nextFloat() * 4.0F;
                        int minDelayx = (Integer)scenarios.minTimeBetweenChainShots.get();
                        int maxDelayx = (Integer)scenarios.maxTimeBetweenChainShots.get();
                        cumulativeDelay += minDelayx >= maxDelayx ? minDelayx : this.random.nextInt(minDelayx, maxDelayx + 1);
                        soundsToPlay.add(new AmbientExplosionManager.AmbientSoundData(powerx, cumulativeDelay, false));
                     }
                     break;
                  case SHELLING:
                     float shotPower = 1.0F + this.random.nextFloat() * 3.0F;
                     float impactPower = 5.0F + this.random.nextFloat() * 10.0F;
                     int minDelay = (Integer)scenarios.minShellingDelay.get();
                     int maxDelay = (Integer)scenarios.maxShellingDelay.get();
                     long impactDelay = minDelay >= maxDelay ? minDelay : this.random.nextInt(minDelay, maxDelay + 1);
                     soundsToPlay.add(new AmbientExplosionManager.AmbientSoundData(shotPower, 0L, true));
                     soundsToPlay.add(new AmbientExplosionManager.AmbientSoundData(impactPower, impactDelay, false));
               }

               for (AmbientExplosionManager.AmbientSoundData soundData : soundsToPlay) {
                  this.playSoundForEnvironment(
                     player, player.level(), soundData.power(), chosenEnv, playerInHouse, soundData.delay(), soundData.isShellingShot(), eventPos
                  );
               }
            }
         }
      }

      private Vec3 generateEventPosition(ServerPlayer player) {
         int minDst = (Integer)Config.COMMON.ambient.minExplosionDistance.get();
         int maxDst = (Integer)Config.COMMON.ambient.maxExplosionDistance.get();
         double distance = minDst >= maxDst ? minDst : minDst + this.random.nextDouble() * (maxDst - minDst);
         double angle = this.random.nextDouble() * 2.0 * Math.PI;
         double x = player.getX() + Math.cos(angle) * distance;
         double z = player.getZ() + Math.sin(angle) * distance;
         double y = player.getY();
         return new Vec3(x, y, z);
      }

      private float generatePower() {
         Config.Common.Ambient.PowerTiers weights = Config.COMMON.ambient.powerTiers;
         int totalWeight = (Integer)weights.tier1_weight.get()
            + (Integer)weights.tier2_weight.get()
            + (Integer)weights.tier3_weight.get()
            + (Integer)weights.tier4_weight.get()
            + (Integer)weights.tier5_weight.get();
         if (totalWeight <= 0) {
            return 0.0F;
         } else {
            int roll = this.random.nextInt(totalWeight);
            if ((roll = roll - (Integer)weights.tier1_weight.get()) < 0) {
               return 1.0F + this.random.nextFloat() * 3.0F;
            } else if ((roll = roll - (Integer)weights.tier2_weight.get()) < 0) {
               return 5.0F + this.random.nextFloat() * 10.0F;
            } else if ((roll = roll - (Integer)weights.tier3_weight.get()) < 0) {
               return 16.0F + this.random.nextFloat() * 24.0F;
            } else if ((roll = roll - (Integer)weights.tier4_weight.get()) < 0) {
               return 41.0F + this.random.nextFloat() * 39.0F;
            } else {
               return roll - weights.tier5_weight.get() < 0
                  ? 81.0F + this.random.nextFloat() * (((Double)Config.COMMON.ambient.maxAmbientExplosionPower.get()).floatValue() - 81.0F)
                  : 0.0F;
            }
         }
      }

      private AmbientExplosionManager.SoundEnvironment determineSoundEnvironment(ServerPlayer player, Vec3 eventPos) {
         boolean isPlayerInCave = ServerExplosionHandler.isInNaturalCave(player.level(), player.blockPosition());
         Config.Common.Ambient.SoundTypes soundTypes = Config.COMMON.ambient.soundTypes;
         if (isPlayerInCave) {
            return soundTypes.enableCaveSounds.get() ? AmbientExplosionManager.SoundEnvironment.CAVE : null;
         } else {
            return soundTypes.enableSurfaceSounds.get() ? AmbientExplosionManager.SoundEnvironment.SURFACE : null;
         }
      }

      private void playSoundForEnvironment(
         ServerPlayer player,
         ServerLevel level,
         float power,
         AmbientExplosionManager.SoundEnvironment env,
         boolean playerInHouse,
         long baseDelay,
         boolean isShellingShot,
         Vec3 eventPos
      ) {
         double distance = player.position().distanceTo(eventPos);
         boolean playerInCave = false;
         double explosionY;
         boolean explosionIsInCaveLocation;
         switch (env) {
            case SURFACE:
            default:
               explosionY = eventPos.y();
               explosionIsInCaveLocation = false;
               break;
            case CAVE:
               explosionY = player.getY() + (this.random.nextDouble() - 0.5) * 20.0;
               explosionIsInCaveLocation = true;
               playerInCave = true;
               if (!isShellingShot && (Boolean)Config.COMMON.ambient.soundTypes.enableAmbientCaveDust.get()) {
                  PacketHandler.INSTANCE.send(PacketHandler.player(player), new SpawnAmbientCaveDustPacket(power));
                  if (this.random.nextDouble() < 0.3 + power * 0.02) {
                     ExplosionOverhaul.addDelayedSound(
                        player,
                        ModSounds.DUST_SOUND.get(),
                        SoundSource.AMBIENT,
                        (float)player.getX(),
                        (float)player.getY(),
                        (float)player.getZ(),
                        0.7F,
                        1.0F,
                        player.getRandom().nextLong(),
                        baseDelay + this.random.nextInt(40)
                     );
                  }

                  if (this.random.nextDouble() < 0.05 + power * 0.005 && power > 15.0F) {
                     ExplosionOverhaul.addDelayedSound(
                        player,
                        ModSounds.FALLING_STONES_SOUND.get(),
                        SoundSource.AMBIENT,
                        (float)player.getX(),
                        (float)player.getY(),
                        (float)player.getZ(),
                        0.9F,
                        1.0F,
                        player.getRandom().nextLong(),
                        baseDelay + this.random.nextInt(50)
                     );
                  }
               }
         }

         Vec3 finalExplosionPos = new Vec3(eventPos.x(), explosionY, eventPos.z());
         List<SoundEvent> soundPool = ServerExplosionHandler.getSoundPool(level, power, distance, playerInHouse, explosionIsInCaveLocation);
         if (soundPool != null && !soundPool.isEmpty()) {
            SoundEvent sound = soundPool.get(this.random.nextInt(soundPool.size()));
            Identifier soundId = BuiltInRegistries.SOUND_EVENT.getKey(sound);
            if (soundId != null) {
               float volume = Math.min(power * 10.0F, 90.0F);
               float pitch = 0.95F + this.random.nextFloat() * 0.1F;
               double speedOfSound = 17.15;
               long delayTicksEffect = baseDelay + (long)(distance / speedOfSound);
               if (!isShellingShot) {
                  ServerExplosionHandler.CameraShakeProfile shakeProfile = AmbientExplosionManager.determineCameraShakeProfile(
                     power, distance, playerInCave, level
                  );
                  if (shakeProfile.intensity() > 0.0F && shakeProfile.durationTicks() > 0) {
                     int delayTicks = (int)Math.max(0L, Math.round(distance / speedOfSound));
                     PacketHandler.INSTANCE
                        .send(
                           PacketHandler.player(player),
                           new CameraShakePacket(shakeProfile.intensity(), shakeProfile.durationTicks(), shakeProfile.pushIntensity(), delayTicks)
                        );
                  }

                  float lampFlickerPowerThreshold;
                  if (distance > 1000.0) {
                     lampFlickerPowerThreshold = 31.0F;
                  } else if (distance > 500.0) {
                     lampFlickerPowerThreshold = 20.0F;
                  } else if (distance > 50.0) {
                     lampFlickerPowerThreshold = 10.0F;
                  } else {
                     lampFlickerPowerThreshold = 4.0F;
                  }

                  if (power >= lampFlickerPowerThreshold) {
                     // Lamp flicker disabled (no block modification).
                  }
               }

               boolean useAmbientSound = env == AmbientExplosionManager.SoundEnvironment.CAVE;
               if (useAmbientSound) {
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
                  PacketHandler.INSTANCE
                     .send(PacketHandler.player(player), new PlayTrackedSoundPacket(finalExplosionPos, soundId, volume, pitch, delayTicksEffect, playerInHouse));
               }
            }
         }
      }
   }

   private enum SoundEnvironment {
      SURFACE,
      CAVE;
   }
}

