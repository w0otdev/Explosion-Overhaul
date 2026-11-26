package com.vinlanx.explosionoverhaul.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.vinlanx.explosionoverhaul.Config;
import com.vinlanx.explosionoverhaul.ExplosionOverhaul;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

public class ExplosionTextureManager {
   private static final ExplosionTextureManager INSTANCE = new ExplosionTextureManager();
   private final Map<Integer, DynamicTexture> textures = new HashMap<>();
   private final Map<Integer, Identifier> resourceLocations = new HashMap<>();
   private final Map<Integer, SingleQuadParticle.Layer> layers = new HashMap<>();
   public static final int INDEX_SOFT_GLOW = 0;
   public static final int INDEX_SOFT_GLOW_E = 1;
   public static final int GLOW_BASE_START = 2;
   public static final int GLOW_EMISSIVE_START = 6;
   public static final int GLOW2_BASE_START = 10;
   public static final int GLOW2_EMISSIVE_START = 14;
   public static final int SGLOW_BASE_START = 18;
   public static final int SGLOW_EMISSIVE_START = 22;

   public static ExplosionTextureManager getInstance() {
      return INSTANCE;
   }

   private ExplosionTextureManager() {
   }

   public void reload() {
      this.clear();
      if (Minecraft.getInstance().getResourceManager() != null) {
         ExplosionOverhaul.LOGGER.info("Reloading Explosion Texture Manager...");
         this.loadTexture(0, "soft_glow.png");
         this.loadTexture(1, "soft_glow_e.png");
         Config.Client.ParticleRenderMode mode = Config.CLIENT.particleRenderMode.get();
         if (mode == Config.Client.ParticleRenderMode.VANILA) {
            ExplosionOverhaul.LOGGER.info("Vanilla mode active - skipping high-res sheet loading to save VRAM.");
         } else {
            Config.Client.GlowTextureQuality quality = Config.CLIENT.glowTextureQuality.get();
            boolean is64 = quality == Config.Client.GlowTextureQuality.QUALITY_64;
            this.loadSheetGroup(2, "glow/glow_sheet_", is64);
            this.loadSheetGroup(6, "glow/glow_e_sheet_", is64);
            this.loadSheetGroup(10, "glow_2/glow_2_sheet_", is64);
            this.loadSheetGroup(14, "glow_2/glow_2_e_sheet_", is64);
            this.loadSheetGroup(18, "sglow/sglow_sheet_", is64);
            this.loadSheetGroup(22, "sglow/sglow_e_sheet_", is64);
            ExplosionOverhaul.LOGGER.info("Explosion sheets loaded successfully (Quality: {}).", is64 ? "64" : "256");
         }
      }
   }

   private void loadSheetGroup(int startIndex, String prefix, boolean is64) {
      String pathPrefix = is64 ? prefix.replace("/", "/64/") : prefix;
      for (int i = 0; i < 4; i++) {
         this.loadTexture(startIndex + i, pathPrefix + (i + 1) + ".png");
      }
   }

   private void loadTexture(int index, String path) {
      Identifier fullPath = Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "explosions/" + path);
      try (InputStream is = Minecraft.getInstance().getResourceManager().getResource(fullPath).orElseThrow().open()) {
         NativeImage image = NativeImage.read(is);
         DynamicTexture texture = new DynamicTexture(() -> "explosionoverhaul:explosion_sheet_" + index, image);
         Identifier loc = Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "dynamic/explosion_sheet_" + index);
         Minecraft.getInstance().getTextureManager().register(loc, texture);
         this.textures.put(index, texture);
         this.resourceLocations.put(index, loc);
         this.layers.put(index, new SingleQuadParticle.Layer(true, loc, RenderPipelines.TRANSLUCENT_PARTICLE, RenderPipelines.OIT_PARTICLE));
      } catch (Exception e) {
         ExplosionOverhaul.LOGGER.error("Failed to load explosion sheet from {}: {}", fullPath, e.getMessage());
      }
   }

   public Identifier getTexture(int index) {
      Identifier loc = this.resourceLocations.get(index);
      if (loc == null) {
         loc = this.resourceLocations.get(0);
      }
      return loc == null ? Identifier.withDefaultNamespace("textures/particle/generic_0.png") : loc;
   }

   public SingleQuadParticle.Layer getLayer(int index) {
      SingleQuadParticle.Layer layer = this.layers.get(index);
      if (layer == null) {
         layer = this.layers.get(0);
      }
      return layer != null ? layer : SingleQuadParticle.Layer.TRANSLUCENT;
   }

   public void clear() {
      TextureManager textureManager = Minecraft.getInstance().getTextureManager();
      this.resourceLocations.values().forEach(textureManager::release);
      this.textures.clear();
      this.resourceLocations.clear();
      this.layers.clear();
   }
}
