package com.vinlanx.explosionoverhaul;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.mojang.logging.LogUtils;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

public class ExplosionOverhaul implements ModInitializer {
   public static final String MODID = "explosionoverhaul";
   public static final Logger LOGGER = LogUtils.getLogger();
   private static final Map<String, ExplosionOverhaul.ExplosionSourceMode> SOURCE_MODES = new HashMap<>();
   private static final List<String> EXPLOSION_BLACKLIST = new ArrayList<>();
   private static final List<String> DEFAULT_BLACKLIST = List.of(
      "ancient_elements:block_of_raw_infernal_ore",
      "ancient_elements:celestium_ore",
      "ancient_elements:deepslate_frost_ore",
      "ancient_elements:deepslate_jungle_steel_ore",
      "ancient_elements:deepslate_lead_ore",
      "ancient_elements:deepslate_steel_ore",
      "ancient_elements:deepslate_tin_ore",
      "ancient_elements:deepslate_titanium_ore",
      "ancient_elements:ender_steel_ore",
      "ancient_elements:endrium_ore",
      "ancient_elements:frost_ore",
      "ancient_elements:infernal_ore",
      "ancient_elements:jungle_steel_ore",
      "ancient_elements:lead_ore",
      "ancient_elements:meteorite_ore",
      "ancient_elements:nether_steel_ore",
      "ancient_elements:palladium_ore",
      "ancient_elements:spectrillium_ore",
      "ancient_elements:steel_ore",
      "ancient_elements:tin_ore",
      "ancient_elements:titanium_ore",
      "ancient_elements:void_steel_ore",
      "mofus_better_end_:void_portal_block",
      "mofus_better_end_:void_portal_igniter",
      "mofus_better_end_:star_portal"
   );
   private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("explosionoverhaul");
   private static final Path BLACKLIST_JSON = CONFIG_DIR.resolve("DestroyingBlacklist.json");
   private static final Path SOURCE_MODES_JSON = CONFIG_DIR.resolve("ExplosionSourceBlacklist.json");
   private static final List<ExplosionOverhaul.DelayedSound> delayedSounds = Collections.synchronizedList(new ArrayList<>());
   private static final List<ExplosionOverhaul.DelayedParticle> delayedParticles = Collections.synchronizedList(new ArrayList<>());

   @Override
   public void onInitialize() {
      Config.load();
      ensureConfigDirectory();
      loadBlacklistFromJson();
      loadSourceModesFromJson();

      ModSounds.register();
      ModParticles.register();
      ModBlocks.register();
      ModItems.register();
      ModBlockEntities.register();
      ModCreativeTabs.register();
      PacketHandler.register();

      CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> ModCommands.register(dispatcher));

      ServerLifecycleEvents.SERVER_STARTED.register(PacketHandler::setServer);
      ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
         PacketHandler.setServer(null);
         delayedSounds.clear();
         delayedParticles.clear();
      });

      ServerTickEvents.END_SERVER_TICK.register(ExplosionOverhaul::onServerTick);

      ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
         AmbientExplosionManager.onPlayerLoggedIn(handler.getPlayer()));
      ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
         AmbientExplosionManager.onPlayerLoggedOut(handler.getPlayer()));

      LOGGER.info("Explosion Overhaul (Fabric 26.3 - No Block Breaking/Modification) initialized.");
   }

   private static void onServerTick(MinecraftServer server) {
      AmbientExplosionManager.onServerTick(server.overworld());

      synchronized (delayedSounds) {
         delayedSounds.removeIf(delayedSound -> {
            delayedSound.ticksRemaining--;
            if (delayedSound.ticksRemaining <= 0L) {
               delayedSound.play();
               return true;
            }
            return false;
         });
      }

      synchronized (delayedParticles) {
         delayedParticles.removeIf(delayedParticle -> {
            delayedParticle.ticksRemaining--;
            if (delayedParticle.ticksRemaining <= 0L) {
               delayedParticle.spawn();
               if (delayedParticle.durationTicks > 1L) {
                  delayedParticle.durationTicks--;
                  delayedParticle.ticksRemaining = 1L;
                  return false;
               }
               return true;
            }
            return false;
         });
      }
   }

   private static void ensureConfigDirectory() {
      try {
         Files.createDirectories(CONFIG_DIR);
         writeConfigReadme();
      } catch (Exception e) {
         LOGGER.warn("Failed to create config/explosionoverhaul directory", e);
      }
   }

   private static void writeConfigReadme() {
      Path readmePath = CONFIG_DIR.resolve("README.md");
      if (!Files.exists(readmePath)) {
         try {
            String content = "# Explosion Overhaul Config Helpers\n\n"
               + "## Note on This Build\n"
               + "Block breaking, craters, fire placement, glass shattering, dripstone falling, and lamp flickering are disabled in this build.\n\n"
               + "### ExplosionSourceBlacklist.json\n"
               + "- **Format**: `{\"namespace:entity_id\": \"MODE\"}`\n"
               + "- **Modes**: `DEFAULT`, `VANILLA`, `NO_DESTRUCTION`, `NO_DESTRUCTION_GLASSWORKS`\n";
            Files.writeString(readmePath, content);
         } catch (Exception e) {
            LOGGER.warn("Failed to write config README.md", e);
         }
      }
   }

   private static void loadBlacklistFromJson() {
      ensureConfigDirectory();
      Gson gson = new GsonBuilder().setPrettyPrinting().create();

      try {
         if (!Files.exists(BLACKLIST_JSON)) {
            try (Writer w = Files.newBufferedWriter(BLACKLIST_JSON)) {
               gson.toJson(DEFAULT_BLACKLIST, w);
            }
            EXPLOSION_BLACKLIST.clear();
            EXPLOSION_BLACKLIST.addAll(DEFAULT_BLACKLIST);
            return;
         }

         try (Reader r = Files.newBufferedReader(BLACKLIST_JSON)) {
            List<String> list = gson.fromJson(r, new TypeToken<List<String>>() {}.getType());
            if (list != null) {
               EXPLOSION_BLACKLIST.clear();
               EXPLOSION_BLACKLIST.addAll(list);
            }
         }
      } catch (Exception e) {
         LOGGER.warn("Failed to load DestroyingBlacklist.json, falling back to defaults", e);
         EXPLOSION_BLACKLIST.clear();
         EXPLOSION_BLACKLIST.addAll(DEFAULT_BLACKLIST);
      }
   }

   private static void loadSourceModesFromJson() {
      ensureConfigDirectory();
      Gson gson = new GsonBuilder().setPrettyPrinting().create();

      try {
         if (!Files.exists(SOURCE_MODES_JSON)) {
            SOURCE_MODES.clear();
            try (Writer w = Files.newBufferedWriter(SOURCE_MODES_JSON)) {
               gson.toJson(SOURCE_MODES, w);
            }
            return;
         }

         try (Reader r = Files.newBufferedReader(SOURCE_MODES_JSON)) {
            Map<String, ExplosionOverhaul.ExplosionSourceMode> map = gson.fromJson(
               r, new TypeToken<Map<String, ExplosionOverhaul.ExplosionSourceMode>>() {}.getType()
            );
            if (map != null) {
               SOURCE_MODES.clear();
               SOURCE_MODES.putAll(map);
            }
         }
      } catch (Exception e) {
         LOGGER.warn("Failed to load ExplosionSourceBlacklist.json", e);
      }
   }

   public static ExplosionOverhaul.ExplosionSourceMode getSourceMode(String id) {
      return SOURCE_MODES.getOrDefault(id, ExplosionOverhaul.ExplosionSourceMode.DEFAULT);
   }

   public static Map<String, ExplosionOverhaul.ExplosionSourceMode> getSourceModes() {
      return new HashMap<>(SOURCE_MODES);
   }

   public static void setSourceModes(Map<String, ExplosionOverhaul.ExplosionSourceMode> modes) {
      SOURCE_MODES.clear();
      SOURCE_MODES.putAll(modes);
      Gson gson = new GsonBuilder().setPrettyPrinting().create();
      try (Writer w = Files.newBufferedWriter(SOURCE_MODES_JSON)) {
         gson.toJson(SOURCE_MODES, w);
      } catch (Exception e) {
         LOGGER.warn("Failed to save ExplosionSourceBlacklist.json", e);
      }
   }

   public static List<String> getExplosionBlacklistList() {
      return new ArrayList<>(EXPLOSION_BLACKLIST);
   }

   public static List<String> getDefaultExplosionBlacklist() {
      return new ArrayList<>(DEFAULT_BLACKLIST);
   }

   public static void setExplosionBlacklistFromList(List<String> list) {
      EXPLOSION_BLACKLIST.clear();
      for (String s : list) {
         if (s != null && !s.isBlank()) {
            EXPLOSION_BLACKLIST.add(s.trim());
         }
      }
      Gson gson = new GsonBuilder().setPrettyPrinting().create();
      try (Writer w = Files.newBufferedWriter(BLACKLIST_JSON)) {
         gson.toJson(getExplosionBlacklistList(), w);
      } catch (Exception e) {
         LOGGER.warn("Failed to save DestroyingBlacklist.json", e);
      }
   }

   public static boolean isBlockBlacklisted(Block block) {
      Identifier blockId = BuiltInRegistries.BLOCK.getKey(block);
      return blockId != null && EXPLOSION_BLACKLIST.contains(blockId.toString());
   }

   public static boolean isBlockStateBlacklisted(BlockState state) {
      Identifier blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
      return blockId != null && EXPLOSION_BLACKLIST.contains(blockId.toString());
   }

   public static void addDelayedSound(
      ServerPlayer player, SoundEvent sound, SoundSource source, float x, float y, float z, float volume, float pitch, long seed, long delayTicks
   ) {
      if (player.connection != null) {
         if (delayTicks <= 0L) {
            player.connection.send(new ClientboundSoundPacket(BuiltInRegistries.SOUND_EVENT.wrapAsHolder(sound), source, x, y, z, volume, pitch, seed));
         } else {
            delayedSounds.add(new ExplosionOverhaul.DelayedSound(player, sound, source, x, y, z, volume, pitch, seed, delayTicks));
         }
      }
   }

   public static void addDelayedParticle(
      ServerLevel level,
      BlockParticleOption particleOption,
      double x,
      double y,
      double z,
      int count,
      double dx,
      double dy,
      double dz,
      double speed,
      long delayTicks,
      long durationTicks
   ) {
      if (delayTicks <= 0L && durationTicks <= 1L) {
         level.sendParticles(particleOption, x, y, z, count, dx, dy, dz, speed);
      } else {
         delayedParticles.add(
            new ExplosionOverhaul.DelayedParticle(level, particleOption, x, y, z, count, dx, dy, dz, speed, delayTicks, Math.max(1L, durationTicks))
         );
      }
   }

   public static class CaveEffects {
      public static void spawnFallingBlocksAndDust(ServerLevel level, Vec3 explosionPos, ServerPlayer player, float power, long initialDelayTicks) {
         RandomSource random = level.getRandom();
         long maxEffectOverallDurationTicks = (2 + random.nextInt(5)) * 20L;
         int totalEffectSpawns = Math.min(15 + (int)(power / 5.0F * 3.0F), 60);

         for (int i = 0; i < totalEffectSpawns; i++) {
            long individualDelay = initialDelayTicks + random.nextInt((int)maxEffectOverallDurationTicks / 2);
            long randomDurationTicks = 10 + random.nextInt(40);
            spawnEffectAtPlayer(level, player, individualDelay, random, power, randomDurationTicks);
         }
      }

      private static void spawnEffectAtPlayer(ServerLevel level, ServerPlayer player, long delayTicks, RandomSource random, float power, long durationTicks) {
         int xOffset = random.nextInt(21) - 10;
         int zOffset = random.nextInt(21) - 10;
         int ySearchStart = (int)player.getY() + 3 + random.nextInt(4);
         BlockPos playerBlockPos = player.blockPosition();
         BlockPos checkPosBase = new BlockPos(playerBlockPos.getX() + xOffset, ySearchStart, playerBlockPos.getZ() + zOffset);
         BlockPos effectPos = null;

         for (int i = 0; i < 8; i++) {
            BlockPos currentCheck = checkPosBase.below(i);
            if (level.isLoaded(currentCheck) && !(currentCheck.getY() <= player.getY() - 1.0)) {
               BlockState currentState = level.getBlockState(currentCheck);
               if (currentState.isSolid() && !currentState.isAir()) {
                  BlockState aboveState = level.getBlockState(currentCheck.above());
                  if (aboveState.isAir() || level.getBlockState(currentCheck.below()).isAir()) {
                     effectPos = currentCheck;
                     break;
                  }
               }
            }
         }

         if (effectPos != null && effectPos.getY() > level.getMinY()) {
            BlockState blockState = level.getBlockState(effectPos);
            if (blockState.isAir()) {
               return;
            }

            Identifier registryName = BuiltInRegistries.BLOCK.getKey(blockState.getBlock());
            String name = registryName != null ? registryName.getPath() : "";
            boolean isSpecialBlock = name.contains("bedrock")
               || name.contains("end_portal")
               || name.contains("end_portal_frame")
               || name.contains("command_block")
               || name.contains("barrier");
            if (isSpecialBlock) {
               return;
            }

            int particleCount = Math.min(8 + (int)(power / 10.0F * 1.5), 25);
            ExplosionOverhaul.addDelayedParticle(
               level,
               new BlockParticleOption(ParticleTypes.FALLING_DUST, blockState),
               effectPos.getX() + 0.5,
               effectPos.getY() + 0.2,
               effectPos.getZ() + 0.5,
               particleCount,
               0.3,
               0.3,
               0.3,
               0.02,
               delayTicks,
               durationTicks
            );
            if (random.nextDouble() < 0.3 + power * 0.02) {
               ExplosionOverhaul.addDelayedSound(
                  player,
                  ModSounds.DUST_SOUND.get(),
                  SoundSource.BLOCKS,
                  effectPos.getX() + 0.5F,
                  effectPos.getY() + 0.5F,
                  effectPos.getZ() + 0.5F,
                  0.6F + random.nextFloat() * 0.4F,
                  0.85F + random.nextFloat() * 0.3F,
                  player.getRandom().nextLong(),
                  delayTicks + random.nextInt(10)
               );
            }

            if (random.nextDouble() < 0.03 + power * 0.005 && power > 10.0F) {
               ExplosionOverhaul.addDelayedSound(
                  player,
                  ModSounds.FALLING_STONES_SOUND.get(),
                  SoundSource.BLOCKS,
                  effectPos.getX() + 0.5F,
                  effectPos.getY() + 0.5F,
                  effectPos.getZ() + 0.5F,
                  0.8F + random.nextFloat() * 0.2F,
                  0.9F + random.nextFloat() * 0.2F,
                  player.getRandom().nextLong(),
                  delayTicks + random.nextInt(20)
               );
            }
         }
      }
   }

   public static class DelayedParticle {
      public ServerLevel level;
      public BlockParticleOption particleOption;
      public double x;
      public double y;
      public double z;
      public int count;
      public double dx;
      public double dy;
      public double dz;
      public double speed;
      public long ticksRemaining;
      public long durationTicks;

      public DelayedParticle(
         ServerLevel level,
         BlockParticleOption particleOption,
         double x,
         double y,
         double z,
         int count,
         double dx,
         double dy,
         double dz,
         double speed,
         long ticksRemaining,
         long durationTicks
      ) {
         this.level = level;
         this.particleOption = particleOption;
         this.x = x;
         this.y = y;
         this.z = z;
         this.count = count;
         this.dx = dx;
         this.dy = dy;
         this.dz = dz;
         this.speed = speed;
         this.ticksRemaining = ticksRemaining;
         this.durationTicks = durationTicks;
      }

      public void spawn() {
         int particlesPerSpawn = Math.max(1, this.count / (int)Math.max(1L, this.durationTicks));
         this.level.sendParticles(this.particleOption, this.x, this.y, this.z, particlesPerSpawn, this.dx, this.dy, this.dz, this.speed);
      }
   }

   public static class DelayedSound {
      public ServerPlayer player;
      public SoundEvent sound;
      public SoundSource source;
      public float x;
      public float y;
      public float z;
      public float volume;
      public float pitch;
      public long seed;
      public long ticksRemaining;

      public DelayedSound(
         ServerPlayer player, SoundEvent sound, SoundSource source, float x, float y, float z, float volume, float pitch, long seed, long ticksRemaining
      ) {
         this.player = player;
         this.sound = sound;
         this.source = source;
         this.x = x;
         this.y = y;
         this.z = z;
         this.volume = volume;
         this.pitch = pitch;
         this.seed = seed;
         this.ticksRemaining = ticksRemaining;
      }

      public void play() {
         if (this.player.connection != null) {
            this.player.connection.send(
               new ClientboundSoundPacket(
                  BuiltInRegistries.SOUND_EVENT.wrapAsHolder(this.sound), this.source, this.x, this.y, this.z, this.volume, this.pitch, this.seed
               )
            );
         }
      }
   }

   public enum ExplosionSourceMode {
      DEFAULT,
      VANILLA,
      NO_DESTRUCTION,
      NO_DESTRUCTION_GLASSWORKS;
   }
}
