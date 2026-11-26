package com.vinlanx.explosionoverhaul;

import com.mojang.logging.LogUtils;
import com.vinlanx.explosionoverhaul.client.Blur;
import com.vinlanx.explosionoverhaul.client.CameraShakeConcussionEffect;
import com.vinlanx.explosionoverhaul.client.ClientEffects;
import com.vinlanx.explosionoverhaul.client.ConcussionAudioEffect;
import com.vinlanx.explosionoverhaul.client.ConcussionSoundManager;
import com.vinlanx.explosionoverhaul.client.CustomGlowParticleProvider;
import com.vinlanx.explosionoverhaul.client.DeafnessConcussionEffect;
import com.vinlanx.explosionoverhaul.client.ExplosionTextureManager;
import com.vinlanx.explosionoverhaul.client.ExplosionWindController;
import com.vinlanx.explosionoverhaul.client.LineSparkParticleProvider;
import com.vinlanx.explosionoverhaul.client.LowPassConcussionEffect;
import com.vinlanx.explosionoverhaul.client.ModKeyMappings;
import com.vinlanx.explosionoverhaul.client.PlasmaParticle;
import com.vinlanx.explosionoverhaul.client.SmokeParticle;
import com.vinlanx.explosionoverhaul.client.SoundPhysicsCompatibility;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.SimpleReloadListener;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.PreparableReloadListener.SharedState;
import org.slf4j.Logger;

public class ExplosionOverhaulClient implements ClientModInitializer {
   private static final Logger LOGGER = LogUtils.getLogger();

   @Override
   public void onInitializeClient() {
      ModKeyMappings.register();
      ScanKeyHandler.register();
      SoundPhysicsCompatibility.init();
      PacketHandler.registerClientReceivers();

      ParticleProviderRegistry particleRegistry = ParticleProviderRegistry.getInstance();
      particleRegistry.register(ModParticles.CUSTOM_GLOW.get(), CustomGlowParticleProvider::new);
      particleRegistry.register(ModParticles.PLASMA.get(), PlasmaParticle.Provider::new);
      particleRegistry.register(ModParticles.CUSTOM_SMOKE.get(), SmokeParticle.Provider::new);
      particleRegistry.register(ModParticles.LINE_SPARK.get(), LineSparkParticleProvider::new);

      ClientTickEvents.END_CLIENT_TICK.register(client -> {
         ClientSoundHandler.onClientTick();
         ClientEffects.onClientTick();
         DeafnessConcussionEffect.onClientTick();
         LowPassConcussionEffect.onClientTick();
         ConcussionAudioEffect.onClientTick();
         ConcussionSoundManager.onClientTick();
         ScanKeyHandler.onClientTick();
         ClientSetup.preWarmParticles(client);
      });

      ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientSetup.onClientLogout());

      HudElementRegistry.addLast(
         Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "hud_overlay"),
         (guiGraphics, deltaTracker) -> {
            ClientEffects.renderFlash(guiGraphics);
            ConcussionAudioEffect.renderHeartbeatHUD(guiGraphics);
         }
      );

      ResourceLoader.get(PackType.CLIENT_RESOURCES).registerReloadListener(
         Identifier.fromNamespaceAndPath(ExplosionOverhaul.MODID, "texture_preloader"),
         new ClientSetup.TexturePreloader()
      );
   }

   public static class ClientSetup {
      private static boolean hasPreWarmed = false;

      public static void preWarmParticles(Minecraft client) {
         if (!hasPreWarmed && client.level != null && client.player != null) {
            ExplosionOverhaulClient.LOGGER.info("Pre-warming explosion particle render pipeline...");
            ClientLevel level = client.level;
            double x = client.player.getX();
            double y = -200.0;
            double z = client.player.getZ();
            level.addParticle(new PlasmaParticleOptions(1.0F), x, y, z, 0.0, 0.0, 0.0);
            level.addParticle(new CustomGlowParticleOptions(0, 1.0F, 0.01F, 0, (float)y, 4.0F, 0.0F), x, y, z, 0.0, 0.0, 0.0);
            level.addParticle(new CustomGlowParticleOptions(0, 1.0F, 0.01F, 1, (float)y, 4.0F, 0.0F), x, y, z, 0.0, 0.0, 0.0);
            level.addParticle(new CustomGlowParticleOptions(0, 1.0F, 0.01F, 2, (float)y, 4.0F, 0.0F), x, y, z, 0.0, 0.0, 0.0);
            hasPreWarmed = true;
            ExplosionOverhaulClient.LOGGER.info("Explosion particle pipeline pre-warmed successfully.");
         }
      }

      public static void onClientLogout() {
         ExplosionOverhaulClient.LOGGER.info("Player logged out, resetting particle pre-warmer and concussion state.");
         hasPreWarmed = false;
         Blur.stop();
         CameraShakeConcussionEffect.stop();
         DeafnessConcussionEffect.stop();
         LowPassConcussionEffect.stop();
         ExplosionWindController.reset();
         ScanProgressHUD.reset();
         ScanPromptHUD.setVisible(false);
         ScanLoadPromptHUD.setVisible(false);
         ScanInfoHUD.setVisible(false);
         ScanLoadInfoHUD.setVisible(false);
      }

      public static class TexturePreloader extends SimpleReloadListener<List<Identifier>> {
         @Override
         protected List<Identifier> prepare(SharedState state) {
            return state.resourceManager()
               .listResources("textures", path -> path.getNamespace().equals(ExplosionOverhaul.MODID) && path.getPath().endsWith(".png"))
               .keySet()
               .stream()
               .toList();
         }

         @Override
         protected void apply(List<Identifier> locationsToLoad, SharedState state) {
            if (!locationsToLoad.isEmpty()) {
               ExplosionOverhaulClient.LOGGER.info("Preloading {} textures from '{}'...", locationsToLoad.size(), ExplosionOverhaul.MODID);
               var textureManager = Minecraft.getInstance().getTextureManager();
               for (Identifier location : locationsToLoad) {
                  textureManager.getTexture(location);
               }
            }
            ExplosionTextureManager.getInstance().reload();
            ExplosionOverhaulClient.LOGGER.info("Finished preloading textures for Explosion Overhaul.");
         }
      }
   }
}
