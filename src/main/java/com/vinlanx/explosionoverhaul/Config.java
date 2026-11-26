package com.vinlanx.explosionoverhaul;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;

public class Config {
   private static final Logger LOGGER = LogUtils.getLogger();
   private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
   private static final Path CONFIG_DIR = FabricLoader.getInstance().getConfigDir().resolve("explosionoverhaul");
   private static final Path CONFIG_PATH = CONFIG_DIR.resolve("explosionoverhaul-client.toml");
   private static final Path LEGACY_JSON_PATH = FabricLoader.getInstance().getConfigDir().resolve("explosionoverhaul.json");
   private static final Path LEGACY_CLIENT_TOML = FabricLoader.getInstance().getConfigDir().resolve("explosionoverhaul-client.toml");
   private static final Path LEGACY_COMMON_TOML = FabricLoader.getInstance().getConfigDir().resolve("explosionoverhaul-common.toml");
   private static final Path CONFIG_COMMON_PATH = CONFIG_DIR.resolve("explosionoverhaul-common.toml");
   public static final Config.Client CLIENT = new Config.Client();
   public static final Config.Common COMMON = new Config.Common();

   public static void load() {
      Config.RootData data = new Config.RootData();

      try {
         if (Files.exists(LEGACY_JSON_PATH)) {
            if (!Files.exists(CONFIG_PATH)) {
               try (BufferedReader reader = Files.newBufferedReader(LEGACY_JSON_PATH)) {
                  JsonElement element = JsonParser.parseReader(reader);
                  if (element.isJsonObject()) {
                     data = GSON.fromJson(element, Config.RootData.class);
                  }
               } catch (IOException e) {
                  LOGGER.warn("Failed to read legacy JSON config {}", LEGACY_JSON_PATH, e);
               }

               Files.createDirectories(CONFIG_PATH.getParent());
               saveClientToml(data);
               saveCommonToml(data);
               Files.deleteIfExists(LEGACY_JSON_PATH);
            } else {
               Files.deleteIfExists(LEGACY_JSON_PATH);
            }
         }

         if (Files.exists(LEGACY_CLIENT_TOML)) {
            try {
               Files.createDirectories(CONFIG_PATH.getParent());
               if (!Files.exists(CONFIG_PATH)) {
                  Files.move(LEGACY_CLIENT_TOML, CONFIG_PATH);
               } else {
                  byte[] bytes = Files.readAllBytes(LEGACY_CLIENT_TOML);
                  Files.write(CONFIG_PATH, bytes);
                  Files.deleteIfExists(LEGACY_CLIENT_TOML);
               }
            } catch (IOException e) {
               LOGGER.warn("Failed to migrate legacy client toml {}", LEGACY_CLIENT_TOML, e);
            }
         }

         if (Files.exists(LEGACY_COMMON_TOML)) {
            try {
               Files.createDirectories(CONFIG_COMMON_PATH.getParent());
               if (!Files.exists(CONFIG_COMMON_PATH)) {
                  Files.move(LEGACY_COMMON_TOML, CONFIG_COMMON_PATH);
               } else {
                  byte[] bytes = Files.readAllBytes(LEGACY_COMMON_TOML);
                  Files.write(CONFIG_COMMON_PATH, bytes);
                  Files.deleteIfExists(LEGACY_COMMON_TOML);
               }
            } catch (IOException e) {
               LOGGER.warn("Failed to migrate legacy common toml {}", LEGACY_COMMON_TOML, e);
            }
         }
      } catch (IOException e) {
         LOGGER.warn("Failed to migrate legacy explosionoverhaul.json", e);
      }

      boolean missingClientFile = !Files.exists(CONFIG_PATH);
      boolean missingCommonFile = !Files.exists(CONFIG_COMMON_PATH);
      if (Files.exists(CONFIG_PATH)) {
         try (BufferedReader reader = Files.newBufferedReader(CONFIG_PATH)) {
            String content = reader.lines().reduce((a, b) -> a + "\n" + b).orElse("");
            parseTomlIntoClient(content, data.client);
         } catch (IOException e) {
            LOGGER.error("Failed to read config file {}", CONFIG_PATH, e);
         }
      }

      if (Files.exists(CONFIG_COMMON_PATH)) {
         try (BufferedReader reader = Files.newBufferedReader(CONFIG_COMMON_PATH)) {
            String content = reader.lines().reduce((a, b) -> a + "\n" + b).orElse("");
            parseTomlIntoCommon(content, data.common);
         } catch (IOException e) {
            LOGGER.error("Failed to read common config file {}", CONFIG_COMMON_PATH, e);
         }
      }

      applySection(CLIENT, data.client);
      applySection(COMMON, data.common);

      // Force-disable all block-breaking and block-modifying features in this port
      COMMON.enableCraterDestruction.set(false);
      COMMON.enableFallingBlocks.set(false);
      COMMON.enableGlassBreaking.set(false);
      COMMON.enableLampFlicker.set(false);
      COMMON.enableDripstoneFalling.set(false);
      COMMON.scan.enableBlockIndexing.set(false);
      COMMON.scan.showScanProgressHUD.set(false);

      try {
         Files.createDirectories(CONFIG_PATH.getParent());
         if (missingCommonFile) {
            populateData(COMMON, data.common);
            saveCommonToml(data);
         }

         if (missingClientFile && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            populateData(CLIENT, data.client);
            saveClientToml(data);
         }
      } catch (IOException e) {
         LOGGER.error("Failed to write default config files", e);
      }
   }

   public static void save() {
      // Ensure block-breaking/modification remains disabled even when saving from UI
      COMMON.enableCraterDestruction.set(false);
      COMMON.enableFallingBlocks.set(false);
      COMMON.enableGlassBreaking.set(false);
      COMMON.enableLampFlicker.set(false);
      COMMON.enableDripstoneFalling.set(false);

      Config.RootData data = new Config.RootData();
      populateData(CLIENT, data.client);
      populateData(COMMON, data.common);

      try {
         Files.createDirectories(CONFIG_PATH.getParent());
         saveToml(data);
      } catch (IOException e) {
         LOGGER.error("Failed to save config file {}", CONFIG_PATH, e);
      }
   }

   public static boolean isFirstLaunch() {
      if (CLIENT.firstLaunchComplete.get()) {
         return false;
      }

      try {
         Boolean fileVal = readFirstLaunchFromFile();
         if (fileVal != null && fileVal) {
            CLIENT.firstLaunchComplete.set(true);
            return false;
         }
      } catch (Exception ignored) {
      }

      return true;
   }

   public static void markFirstLaunchComplete() {
      CLIENT.firstLaunchComplete.set(true);
      save();
   }

   private static Boolean readFirstLaunchFromFile() {
      if (!Files.exists(CONFIG_PATH)) {
         return null;
      }

      try (BufferedReader reader = Files.newBufferedReader(CONFIG_PATH)) {
         String line;
         while ((line = reader.readLine()) != null) {
            String trimmed = line.trim();
            if (trimmed.startsWith("firstLaunchComplete")) {
               int eq = trimmed.indexOf('=');
               if (eq > 0) {
                  String val = trimmed.substring(eq + 1).trim();
                  if (val.startsWith("\"") && val.endsWith("\"")) {
                     val = val.substring(1, val.length() - 1);
                  }

                  return Boolean.parseBoolean(val);
               }
            }
         }
      } catch (IOException ignored) {
      }

      return null;
   }

   private static void applySection(Object holder, Object data) {
      if (holder != null && data != null) {
         for (Field field : holder.getClass().getDeclaredFields()) {
            field.setAccessible(true);

            try {
               Object holderValue = field.get(holder);
               Field dataField = findField(data.getClass(), field.getName());
               if (dataField != null) {
                  dataField.setAccessible(true);
                  Object dataValue = dataField.get(data);
                  if (holderValue instanceof Config.TrackedValue<?> tracked && dataValue != null) {
                     tracked.setUnchecked(dataValue);
                  } else if (holderValue != null) {
                     applySection(holderValue, dataValue);
                  }
               }
            } catch (IllegalAccessException ignored) {
            }
         }
      }
   }

   private static void populateData(Object holder, Object data) {
      if (holder != null && data != null) {
         for (Field field : holder.getClass().getDeclaredFields()) {
            field.setAccessible(true);

            try {
               Object holderValue = field.get(holder);
               Field dataField = findField(data.getClass(), field.getName());
               if (dataField != null) {
                  dataField.setAccessible(true);
                  if (holderValue instanceof Config.TrackedValue<?> tracked) {
                     dataField.set(data, tracked.get());
                  } else if (holderValue != null) {
                     Object nestedData = dataField.get(data);
                     populateData(holderValue, nestedData);
                  }
               }
            } catch (IllegalAccessException ignored) {
            }
         }
      }
   }

   private static Field findField(Class<?> type, String name) {
      try {
         return type.getDeclaredField(name);
      } catch (NoSuchFieldException e) {
         return null;
      }
   }

   private static void saveToml(Config.RootData data) throws IOException {
      if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
         saveClientToml(data);
      }
      saveCommonToml(data);
   }

   private static void saveClientToml(Config.RootData data) throws IOException {
      StringBuilder b = new StringBuilder();
      b.append("#Visual effect settings (client-side only)\n");
      b.append("[\"Render Settings\"]\n");
      b.append("glowTextureQuality = \"").append(data.client.glowTextureQuality).append("\"\n");
      b.append("particleRenderMode = \"").append(data.client.particleRenderMode).append("\"\n");
      b.append("particleSizeScale = ").append(data.client.particleSizeScale).append("\n");
      b.append("firstLaunchComplete = ").append(data.client.firstLaunchComplete).append("\n");
      b.append("enableExplosionParticles = ").append(data.client.enableExplosionParticles).append("\n");
      b.append("enablePlasmaParticles = ").append(data.client.enablePlasmaParticles).append("\n");
      b.append("enablePlasmaSmokeTrail = ").append(data.client.enablePlasmaSmokeTrail).append("\n");
      b.append("plasmaSmokeFrequency = ").append(data.client.plasmaSmokeFrequency).append("\n");
      b.append("plasmaSmokeCount = ").append(data.client.plasmaSmokeCount).append("\n");
      b.append("enableFlashEffect = ").append(data.client.enableFlashEffect).append("\n");
      b.append("flashMaxOpacity = ").append(data.client.flashMaxOpacity).append("\n");
      b.append("enableLineSparks = ").append(data.client.enableLineSparks).append("\n");
      b.append("lineSparkAmountMultiplier = ").append(data.client.lineSparkAmountMultiplier).append("\n");
      b.append("enableGroundDustEffect = ").append(data.client.enableGroundDustEffect).append("\n");
      b.append("groundDustQuality = ").append(data.client.groundDustQuality).append("\n");
      b.append("groundDustRaycastFrequency = ").append(data.client.groundDustRaycastFrequency).append("\n");
      b.append("enableGroundMistEffect = ").append(data.client.enableGroundMistEffect).append("\n");
      b.append("groundMistQuality = ").append(data.client.groundMistQuality).append("\n");
      b.append("groundMistRaycastFrequency = ").append(data.client.groundMistRaycastFrequency).append("\n");
      b.append("enableShockwaveEffect = ").append(data.client.enableShockwaveEffect).append("\n\n");
      b.append("[\"Camera Shake\"]\n");
      b.append("enableCameraShake = ").append(data.client.enableCameraShake).append("\n");
      b.append("cameraShakeAmplifier = ").append(data.client.cameraShakeAmplifier).append("\n\n");
      b.append("[\"Wind System\"]\n");
      b.append("enableWindEffect = ").append(data.client.enableWindEffect).append("\n");
      b.append("windSpeedMultiplier = ").append(data.client.windSpeedMultiplier).append("\n");
      b.append("showWindControls = ").append(data.client.showWindControls).append("\n");
      b.append("windVisualizationOpacity = ").append(data.client.windVisualizationOpacity).append("\n\n");
      b.append("[Concussion]\n");
      b.append("enableConcussion = ").append(data.client.enableConcussion).append("\n");
      b.append("concussionDurationMultiplier = ").append(data.client.concussionDurationMultiplier).append("\n");
      b.append("concussionChanceMultiplier = ").append(data.client.concussionChanceMultiplier).append("\n");
      b.append("enableHeartbeatPulse = ").append(data.client.enableHeartbeatPulse).append("\n");
      b.append("enableCameraSway = ").append(data.client.enableCameraSway).append("\n");
      b.append("cameraSwayIntensity = ").append(data.client.cameraSwayIntensity).append("\n");
      b.append("enableDeafness = ").append(data.client.enableDeafness).append("\n");
      b.append("enableLowPass = ").append(data.client.enableLowPass).append("\n");
      b.append("deafnessChanceMultiplier = ").append(data.client.deafnessChanceMultiplier).append("\n");
      b.append("lowPassChanceMultiplier = ").append(data.client.lowPassChanceMultiplier).append("\n");
      b.append("showHeartbeatHUD = ").append(data.client.showHeartbeatHUD).append("\n");

      try (BufferedWriter writer = Files.newBufferedWriter(CONFIG_PATH)) {
         writer.write(b.toString());
      }
   }

   private static void saveCommonToml(Config.RootData data) throws IOException {
      StringBuilder b = new StringBuilder();
      b.append("# Explosion Overhaul Common Config (block breaking and block modification disabled)\n");
      b.append("[Sounds]\n");
      b.append("enableAdvancedSoundSpeed = ").append(data.common.enableAdvancedSoundSpeed).append("\n\n");
      b.append("[\"Player Shake\"]\n");
      b.append("enablePlayerShake = ").append(data.common.enablePlayerShake).append("\n");
      b.append("playerShakeAmplifier = ").append(data.common.playerShakeAmplifier).append("\n\n");
      b.append("[General]\n");
      b.append("enableFallingBlocks = false\n");
      b.append("enableExplosionClustering = ").append(data.common.enableExplosionClustering).append("\n");
      b.append("maxClusterPower = ").append(data.common.maxClusterPower).append("\n");
      b.append("enableDripstoneFalling = false\n");
      b.append("enableCraterDestruction = false\n");
      b.append("enableGlassBreaking = false\n");
      b.append("enableLampFlicker = false\n\n");
      b.append("[Ambient]\n");
      b.append("enableAmbientExplosions = ").append(data.common.ambient.enableAmbientExplosions).append("\n");
      b.append("minTimeBetweenExplosions = ").append(data.common.ambient.minTimeBetweenExplosions).append("\n");
      b.append("maxTimeBetweenExplosions = ").append(data.common.ambient.maxTimeBetweenExplosions).append("\n");
      b.append("minExplosionDistance = ").append(data.common.ambient.minExplosionDistance).append("\n");
      b.append("maxExplosionDistance = ").append(data.common.ambient.maxExplosionDistance).append("\n");
      b.append("maxAmbientExplosionPower = ").append(data.common.ambient.maxAmbientExplosionPower).append("\n\n");
      b.append("[Ambient.Scenarios]\n");
      b.append("singleExplosionWeight = ").append(data.common.ambient.scenarios.singleExplosionWeight).append("\n");
      b.append("chainReactionWeight = ").append(data.common.ambient.scenarios.chainReactionWeight).append("\n");
      b.append("shellingWeight = ").append(data.common.ambient.scenarios.shellingWeight).append("\n");
      b.append("minChainReactionShots = ").append(data.common.ambient.scenarios.minChainReactionShots).append("\n");
      b.append("maxChainReactionShots = ").append(data.common.ambient.scenarios.maxChainReactionShots).append("\n");
      b.append("minTimeBetweenChainShots = ").append(data.common.ambient.scenarios.minTimeBetweenChainShots).append("\n");
      b.append("maxTimeBetweenChainShots = ").append(data.common.ambient.scenarios.maxTimeBetweenChainShots).append("\n");
      b.append("minShellingDelay = ").append(data.common.ambient.scenarios.minShellingDelay).append("\n");
      b.append("maxShellingDelay = ").append(data.common.ambient.scenarios.maxShellingDelay).append("\n\n");
      b.append("[Ambient.Power_Tiers_Weight]\n");
      b.append("tier1_weight = ").append(data.common.ambient.powerTiers.tier1_weight).append("\n");
      b.append("tier2_weight = ").append(data.common.ambient.powerTiers.tier2_weight).append("\n");
      b.append("tier3_weight = ").append(data.common.ambient.powerTiers.tier3_weight).append("\n");
      b.append("tier4_weight = ").append(data.common.ambient.powerTiers.tier4_weight).append("\n");
      b.append("tier5_weight = ").append(data.common.ambient.powerTiers.tier5_weight).append("\n\n");
      b.append("[Ambient.Sound_Types]\n");
      b.append("enableSurfaceSounds = ").append(data.common.ambient.soundTypes.enableSurfaceSounds).append("\n");
      b.append("enableCaveSounds = ").append(data.common.ambient.soundTypes.enableCaveSounds).append("\n");
      b.append("enableAmbientCaveDust = ").append(data.common.ambient.soundTypes.enableAmbientCaveDust).append("\n");

      try (BufferedWriter writer = Files.newBufferedWriter(CONFIG_COMMON_PATH)) {
         writer.write(b.toString());
      }
   }

   private static void parseTomlIntoClient(String content, Config.ClientData client) {
      String[] lines = content.split("\\r?\\n");
      for (String raw : lines) {
         String line = raw.trim();
         if (!line.isEmpty() && !line.startsWith("#") && !line.startsWith("[")) {
            int eq = line.indexOf('=');
            if (eq > 0) {
               String key = line.substring(0, eq).trim();
               String val = line.substring(eq + 1).trim();
               if (val.startsWith("\"") && val.endsWith("\"")) {
                  val = val.substring(1, val.length() - 1);
               }
               try {
                  switch (key) {
                     case "glowTextureQuality" -> client.glowTextureQuality = Config.Client.GlowTextureQuality.valueOf(val);
                     case "particleRenderMode" -> client.particleRenderMode = Config.Client.ParticleRenderMode.valueOf(val);
                     case "particleSizeScale" -> client.particleSizeScale = Double.parseDouble(val);
                     case "firstLaunchComplete" -> client.firstLaunchComplete = Boolean.parseBoolean(val);
                     case "enableGroundDustEffect" -> client.enableGroundDustEffect = Boolean.parseBoolean(val);
                     case "groundDustQuality" -> client.groundDustQuality = Double.parseDouble(val);
                     case "groundDustRaycastFrequency" -> client.groundDustRaycastFrequency = Integer.parseInt(val);
                     case "enableGroundMistEffect" -> client.enableGroundMistEffect = Boolean.parseBoolean(val);
                     case "groundMistQuality" -> client.groundMistQuality = Double.parseDouble(val);
                     case "groundMistRaycastFrequency" -> client.groundMistRaycastFrequency = Integer.parseInt(val);
                     case "enableExplosionParticles" -> client.enableExplosionParticles = Boolean.parseBoolean(val);
                     case "enablePlasmaParticles" -> client.enablePlasmaParticles = Boolean.parseBoolean(val);
                     case "enablePlasmaSmokeTrail" -> client.enablePlasmaSmokeTrail = Boolean.parseBoolean(val);
                     case "plasmaSmokeFrequency" -> client.plasmaSmokeFrequency = Double.parseDouble(val);
                     case "plasmaSmokeCount" -> client.plasmaSmokeCount = Integer.parseInt(val);
                     case "enableFlashEffect" -> client.enableFlashEffect = Boolean.parseBoolean(val);
                     case "flashMaxOpacity" -> client.flashMaxOpacity = Double.parseDouble(val);
                     case "enableLineSparks" -> client.enableLineSparks = Boolean.parseBoolean(val);
                     case "lineSparkAmountMultiplier" -> client.lineSparkAmountMultiplier = Double.parseDouble(val);
                     case "enableCameraShake" -> client.enableCameraShake = Boolean.parseBoolean(val);
                     case "cameraShakeAmplifier" -> client.cameraShakeAmplifier = Double.parseDouble(val);
                     case "enableShockwaveEffect" -> client.enableShockwaveEffect = Boolean.parseBoolean(val);
                     case "enableWindEffect" -> client.enableWindEffect = Boolean.parseBoolean(val);
                     case "windSpeedMultiplier" -> client.windSpeedMultiplier = Double.parseDouble(val);
                     case "showWindControls" -> client.showWindControls = Boolean.parseBoolean(val);
                     case "windVisualizationOpacity" -> client.windVisualizationOpacity = Double.parseDouble(val);
                     case "enableConcussion" -> client.enableConcussion = Boolean.parseBoolean(val);
                     case "concussionDurationMultiplier" -> client.concussionDurationMultiplier = Double.parseDouble(val);
                     case "concussionChanceMultiplier" -> client.concussionChanceMultiplier = Double.parseDouble(val);
                     case "enableHeartbeatPulse" -> client.enableHeartbeatPulse = Boolean.parseBoolean(val);
                     case "enableCameraSway" -> client.enableCameraSway = Boolean.parseBoolean(val);
                     case "cameraSwayIntensity" -> client.cameraSwayIntensity = Double.parseDouble(val);
                     case "enableDeafness" -> client.enableDeafness = Boolean.parseBoolean(val);
                     case "enableLowPass" -> client.enableLowPass = Boolean.parseBoolean(val);
                     case "deafnessChanceMultiplier" -> client.deafnessChanceMultiplier = Double.parseDouble(val);
                     case "lowPassChanceMultiplier" -> client.lowPassChanceMultiplier = Double.parseDouble(val);
                     case "showHeartbeatHUD" -> client.showHeartbeatHUD = Boolean.parseBoolean(val);
                     default -> {}
                  }
               } catch (Exception ignored) {
               }
            }
         }
      }
   }

   private static void parseTomlIntoCommon(String content, Config.CommonData common) {
      String[] lines = content.split("\\r?\\n");
      for (String raw : lines) {
         String line = raw.trim();
         if (!line.isEmpty() && !line.startsWith("#") && !line.startsWith("[")) {
            int eq = line.indexOf('=');
            if (eq > 0) {
               String key = line.substring(0, eq).trim();
               String val = line.substring(eq + 1).trim();
               if (val.startsWith("\"") && val.endsWith("\"")) {
                  val = val.substring(1, val.length() - 1);
               }
               try {
                  switch (key) {
                     case "enableAdvancedSoundSpeed" -> common.enableAdvancedSoundSpeed = Boolean.parseBoolean(val);
                     case "enablePlayerShake" -> common.enablePlayerShake = Boolean.parseBoolean(val);
                     case "playerShakeAmplifier" -> common.playerShakeAmplifier = Double.parseDouble(val);
                     case "enableExplosionClustering" -> common.enableExplosionClustering = Boolean.parseBoolean(val);
                     case "maxClusterPower" -> common.maxClusterPower = Integer.parseInt(val);
                     case "enableAmbientExplosions" -> common.ambient.enableAmbientExplosions = Boolean.parseBoolean(val);
                     case "minTimeBetweenExplosions" -> common.ambient.minTimeBetweenExplosions = Integer.parseInt(val);
                     case "maxTimeBetweenExplosions" -> common.ambient.maxTimeBetweenExplosions = Integer.parseInt(val);
                     case "minExplosionDistance" -> common.ambient.minExplosionDistance = Integer.parseInt(val);
                     case "maxExplosionDistance" -> common.ambient.maxExplosionDistance = Integer.parseInt(val);
                     case "maxAmbientExplosionPower" -> common.ambient.maxAmbientExplosionPower = Double.parseDouble(val);
                     case "singleExplosionWeight" -> common.ambient.scenarios.singleExplosionWeight = Integer.parseInt(val);
                     case "chainReactionWeight" -> common.ambient.scenarios.chainReactionWeight = Integer.parseInt(val);
                     case "shellingWeight" -> common.ambient.scenarios.shellingWeight = Integer.parseInt(val);
                     case "minChainReactionShots" -> common.ambient.scenarios.minChainReactionShots = Integer.parseInt(val);
                     case "maxChainReactionShots" -> common.ambient.scenarios.maxChainReactionShots = Integer.parseInt(val);
                     case "minTimeBetweenChainShots" -> common.ambient.scenarios.minTimeBetweenChainShots = Integer.parseInt(val);
                     case "maxTimeBetweenChainShots" -> common.ambient.scenarios.maxTimeBetweenChainShots = Integer.parseInt(val);
                     case "minShellingDelay" -> common.ambient.scenarios.minShellingDelay = Integer.parseInt(val);
                     case "maxShellingDelay" -> common.ambient.scenarios.maxShellingDelay = Integer.parseInt(val);
                     case "tier1_weight" -> common.ambient.powerTiers.tier1_weight = Integer.parseInt(val);
                     case "tier2_weight" -> common.ambient.powerTiers.tier2_weight = Integer.parseInt(val);
                     case "tier3_weight" -> common.ambient.powerTiers.tier3_weight = Integer.parseInt(val);
                     case "tier4_weight" -> common.ambient.powerTiers.tier4_weight = Integer.parseInt(val);
                     case "tier5_weight" -> common.ambient.powerTiers.tier5_weight = Integer.parseInt(val);
                     case "enableSurfaceSounds" -> common.ambient.soundTypes.enableSurfaceSounds = Boolean.parseBoolean(val);
                     case "enableCaveSounds" -> common.ambient.soundTypes.enableCaveSounds = Boolean.parseBoolean(val);
                     case "enableAmbientCaveDust" -> common.ambient.soundTypes.enableAmbientCaveDust = Boolean.parseBoolean(val);
                     default -> {}
                  }
               } catch (Exception ignored) {
               }
            }
         }
      }
   }

   private static final class AmbientData {
      boolean enableAmbientExplosions = false;
      int minTimeBetweenExplosions = 1200;
      int maxTimeBetweenExplosions = 6000;
      int minExplosionDistance = 501;
      int maxExplosionDistance = 5001;
      double maxAmbientExplosionPower = 80.0;
      Config.ScenariosData scenarios = new Config.ScenariosData();
      Config.PowerTiersData powerTiers = new Config.PowerTiersData();
      Config.SoundTypesData soundTypes = new Config.SoundTypesData();
   }

   public static class Client {
      public final Config.TrackedValue<Config.Client.GlowTextureQuality> glowTextureQuality = new Config.TrackedValue<>(
         Config.Client.GlowTextureQuality.QUALITY_256
      );
      public final Config.TrackedValue<Config.Client.ParticleRenderMode> particleRenderMode = new Config.TrackedValue<>(
         Config.Client.ParticleRenderMode.REALISTIC
      );
      public final Config.TrackedValue<Double> particleSizeScale = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Boolean> firstLaunchComplete = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Boolean> enableGroundDustEffect = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Double> groundDustQuality = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Integer> groundDustRaycastFrequency = new Config.TrackedValue<>(10);
      public final Config.TrackedValue<Boolean> enableGroundMistEffect = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Double> groundMistQuality = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Integer> groundMistRaycastFrequency = new Config.TrackedValue<>(10);
      public final Config.TrackedValue<Boolean> enableExplosionParticles = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Boolean> enablePlasmaParticles = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Boolean> enablePlasmaSmokeTrail = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Double> plasmaSmokeFrequency = new Config.TrackedValue<>(0.25);
      public final Config.TrackedValue<Integer> plasmaSmokeCount = new Config.TrackedValue<>(1);
      public final Config.TrackedValue<Boolean> enableFlashEffect = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Double> flashMaxOpacity = new Config.TrackedValue<>(0.5);
      public final Config.TrackedValue<Boolean> enableLineSparks = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Double> lineSparkAmountMultiplier = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Boolean> enableCameraShake = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Double> cameraShakeAmplifier = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Boolean> enableShockwaveEffect = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Boolean> showWindControls = new Config.TrackedValue<>(false);
      public final Config.TrackedValue<Double> windVisualizationOpacity = new Config.TrackedValue<>(0.3);
      public final Config.TrackedValue<Boolean> enableWindEffect = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Double> windSpeedMultiplier = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Boolean> enableConcussion = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Double> concussionDurationMultiplier = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Double> concussionChanceMultiplier = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Boolean> enableHeartbeatPulse = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Boolean> enableCameraSway = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Double> cameraSwayIntensity = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Boolean> enableDeafness = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Boolean> enableLowPass = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Double> deafnessChanceMultiplier = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Double> lowPassChanceMultiplier = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Boolean> showHeartbeatHUD = new Config.TrackedValue<>(false);

      public enum GlowTextureQuality {
         QUALITY_256,
         QUALITY_64;
      }

      public enum ParticleRenderMode {
         REALISTIC,
         REALISTIC_2,
         VANILA;
      }
   }

   private static final class ClientData {
      Config.Client.GlowTextureQuality glowTextureQuality = Config.Client.GlowTextureQuality.QUALITY_256;
      Config.Client.ParticleRenderMode particleRenderMode = Config.Client.ParticleRenderMode.REALISTIC;
      double particleSizeScale = 1.0;
      boolean firstLaunchComplete = true;
      boolean enableGroundDustEffect = true;
      double groundDustQuality = 1.0;
      int groundDustRaycastFrequency = 10;
      boolean enableGroundMistEffect = true;
      double groundMistQuality = 1.0;
      int groundMistRaycastFrequency = 10;
      boolean enableExplosionParticles = true;
      boolean enablePlasmaParticles = true;
      boolean enablePlasmaSmokeTrail = true;
      double plasmaSmokeFrequency = 0.25;
      int plasmaSmokeCount = 1;
      boolean enableFlashEffect = true;
      double flashMaxOpacity = 0.5;
      boolean enableLineSparks = true;
      double lineSparkAmountMultiplier = 1.0;
      boolean enableCameraShake = true;
      double cameraShakeAmplifier = 1.0;
      boolean enableShockwaveEffect = true;
      boolean showWindControls = false;
      double windVisualizationOpacity = 0.3;
      boolean enableWindEffect = true;
      double windSpeedMultiplier = 1.0;
      boolean enableConcussion = true;
      double concussionDurationMultiplier = 1.0;
      double concussionChanceMultiplier = 1.0;
      boolean enableHeartbeatPulse = true;
      boolean enableCameraSway = true;
      double cameraSwayIntensity = 1.0;
      boolean enableDeafness = true;
      boolean enableLowPass = true;
      double deafnessChanceMultiplier = 1.0;
      double lowPassChanceMultiplier = 1.0;
      boolean showHeartbeatHUD = false;
   }

   public static class Common {
      public final Config.TrackedValue<Boolean> enablePlayerShake = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Double> playerShakeAmplifier = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Boolean> enableCraterDestruction = new Config.TrackedValue<>(false);
      public final Config.TrackedValue<Boolean> enableFallingBlocks = new Config.TrackedValue<>(false);
      public final Config.TrackedValue<Boolean> enableExplosionClustering = new Config.TrackedValue<>(true);
      public final Config.TrackedValue<Integer> maxClusterPower = new Config.TrackedValue<>(100);
      public final Config.TrackedValue<Boolean> enableGlassBreaking = new Config.TrackedValue<>(false);
      public final Config.TrackedValue<Boolean> enableAsyncCrater = new Config.TrackedValue<>(false);
      public final Config.TrackedValue<Integer> craterMaxThreads = new Config.TrackedValue<>(0);
      public final Config.TrackedValue<Integer> craterApplyBlocksPerTick = new Config.TrackedValue<>(0);
      public final Config.TrackedValue<Integer> craterMaxFallingBlocksPerTick = new Config.TrackedValue<>(0);
      public final Config.TrackedValue<Boolean> enableDirectChunkWrites = new Config.TrackedValue<>(false);
      public final Config.TrackedValue<Integer> craterChunksPerTick = new Config.TrackedValue<>(0);
      public final Config.TrackedValue<Integer> glassBreakingIntervalTicks = new Config.TrackedValue<>(1);
      public final Config.TrackedValue<Integer> glassBlocksPerCycle = new Config.TrackedValue<>(0);
      public final Config.TrackedValue<Double> craterSizeMultiplier = new Config.TrackedValue<>(1.0);
      public final Config.TrackedValue<Double> craterCoreRatio = new Config.TrackedValue<>(0.7);
      public final Config.TrackedValue<Boolean> enableLampFlicker = new Config.TrackedValue<>(false);
      public final Config.TrackedValue<Integer> lampFlickerSearchRadius = new Config.TrackedValue<>(50);
      public final Config.TrackedValue<Boolean> enableDripstoneFalling = new Config.TrackedValue<>(false);
      public final Config.TrackedValue<Integer> dripstoneFallingSearchRadius = new Config.TrackedValue<>(50);
      public final Config.TrackedValue<Boolean> enableAdvancedSoundSpeed = new Config.TrackedValue<>(false);
      public final Config.Common.Ambient ambient = new Config.Common.Ambient();
      public final Config.Common.Scan scan = new Config.Common.Scan();

      public static class Ambient {
         public final Config.TrackedValue<Boolean> enableAmbientExplosions = new Config.TrackedValue<>(false);
         public final Config.TrackedValue<Integer> minTimeBetweenExplosions = new Config.TrackedValue<>(1200);
         public final Config.TrackedValue<Integer> maxTimeBetweenExplosions = new Config.TrackedValue<>(6000);
         public final Config.TrackedValue<Integer> minExplosionDistance = new Config.TrackedValue<>(501);
         public final Config.TrackedValue<Integer> maxExplosionDistance = new Config.TrackedValue<>(5001);
         public final Config.TrackedValue<Double> maxAmbientExplosionPower = new Config.TrackedValue<>(80.0);
         public final Config.Common.Ambient.Scenarios scenarios = new Config.Common.Ambient.Scenarios();
         public final Config.Common.Ambient.PowerTiers powerTiers = new Config.Common.Ambient.PowerTiers();
         public final Config.Common.Ambient.SoundTypes soundTypes = new Config.Common.Ambient.SoundTypes();

         public static class PowerTiers {
            public final Config.TrackedValue<Integer> tier1_weight = new Config.TrackedValue<>(50);
            public final Config.TrackedValue<Integer> tier2_weight = new Config.TrackedValue<>(25);
            public final Config.TrackedValue<Integer> tier3_weight = new Config.TrackedValue<>(15);
            public final Config.TrackedValue<Integer> tier4_weight = new Config.TrackedValue<>(8);
            public final Config.TrackedValue<Integer> tier5_weight = new Config.TrackedValue<>(2);
         }

         public static class Scenarios {
            public final Config.TrackedValue<Integer> singleExplosionWeight = new Config.TrackedValue<>(70);
            public final Config.TrackedValue<Integer> chainReactionWeight = new Config.TrackedValue<>(15);
            public final Config.TrackedValue<Integer> shellingWeight = new Config.TrackedValue<>(15);
            public final Config.TrackedValue<Integer> minChainReactionShots = new Config.TrackedValue<>(3);
            public final Config.TrackedValue<Integer> maxChainReactionShots = new Config.TrackedValue<>(7);
            public final Config.TrackedValue<Integer> minTimeBetweenChainShots = new Config.TrackedValue<>(10);
            public final Config.TrackedValue<Integer> maxTimeBetweenChainShots = new Config.TrackedValue<>(40);
            public final Config.TrackedValue<Integer> minShellingDelay = new Config.TrackedValue<>(40);
            public final Config.TrackedValue<Integer> maxShellingDelay = new Config.TrackedValue<>(140);
         }

         public static class SoundTypes {
            public final Config.TrackedValue<Boolean> enableSurfaceSounds = new Config.TrackedValue<>(true);
            public final Config.TrackedValue<Boolean> enableCaveSounds = new Config.TrackedValue<>(true);
            public final Config.TrackedValue<Boolean> enableAmbientCaveDust = new Config.TrackedValue<>(true);
         }
      }

      public static class Scan {
         public final Config.TrackedValue<Integer> maxScanThreads = new Config.TrackedValue<>(0);
         public final Config.TrackedValue<Integer> cpuUsagePercent = new Config.TrackedValue<>(75);
         public final Config.TrackedValue<Boolean> enableBlockIndexing = new Config.TrackedValue<>(false);
         public final Config.TrackedValue<Boolean> showScanProgressHUD = new Config.TrackedValue<>(false);
      }
   }

   private static final class CommonData {
      boolean enablePlayerShake = true;
      double playerShakeAmplifier = 1.0;
      boolean enableCraterDestruction = false;
      boolean enableFallingBlocks = false;
      boolean enableExplosionClustering = true;
      int maxClusterPower = 100;
      boolean enableGlassBreaking = false;
      boolean enableAsyncCrater = false;
      int craterMaxThreads = 0;
      int craterApplyBlocksPerTick = 0;
      int craterMaxFallingBlocksPerTick = 0;
      boolean enableDirectChunkWrites = false;
      int craterChunksPerTick = 0;
      int glassBreakingIntervalTicks = 1;
      int glassBlocksPerCycle = 0;
      double craterSizeMultiplier = 1.0;
      double craterCoreRatio = 0.7;
      boolean enableLampFlicker = false;
      int lampFlickerSearchRadius = 50;
      boolean enableDripstoneFalling = false;
      int dripstoneFallingSearchRadius = 50;
      boolean enableAdvancedSoundSpeed = false;
      Config.AmbientData ambient = new Config.AmbientData();
      Config.ScanData scan = new Config.ScanData();
   }

   private static final class PowerTiersData {
      int tier1_weight = 50;
      int tier2_weight = 25;
      int tier3_weight = 15;
      int tier4_weight = 8;
      int tier5_weight = 2;
   }

   private static final class RootData {
      Config.ClientData client = new Config.ClientData();
      Config.CommonData common = new Config.CommonData();
   }

   private static final class ScanData {
      int maxScanThreads = 0;
      int cpuUsagePercent = 75;
      boolean enableBlockIndexing = false;
      boolean showScanProgressHUD = false;
   }

   private static final class ScenariosData {
      int singleExplosionWeight = 70;
      int chainReactionWeight = 15;
      int shellingWeight = 15;
      int minChainReactionShots = 3;
      int maxChainReactionShots = 7;
      int minTimeBetweenChainShots = 10;
      int maxTimeBetweenChainShots = 40;
      int minShellingDelay = 40;
      int maxShellingDelay = 140;
   }

   private static final class SoundTypesData {
      boolean enableSurfaceSounds = true;
      boolean enableCaveSounds = true;
      boolean enableAmbientCaveDust = true;
   }

   public static final class TrackedValue<T> {
      private T value;
      private final T defaultValue;

      TrackedValue(T defaultValue) {
         this.value = defaultValue;
         this.defaultValue = defaultValue;
      }

      public T get() {
         return this.value;
      }

      public void set(T newValue) {
         this.value = Objects.requireNonNull(newValue);
      }

      @SuppressWarnings("unchecked")
      void setUnchecked(Object newValue) {
         this.value = (T)newValue;
      }

      public T getDefault() {
         return this.defaultValue;
      }
   }
}
