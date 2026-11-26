package com.vinlanx.explosionoverhaul.client;

import com.vinlanx.explosionoverhaul.Config;
import java.util.Locale;
import java.util.function.DoubleConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ModConfigScreen extends Screen {
   private enum Tab {
      RENDER("Render"),
      CAMERA_WIND("Camera & Wind"),
      CONCUSSION("Concussion"),
      SERVER_AMBIENT("Server / Ambient");

      final String label;

      Tab(String label) {
         this.label = label;
      }
   }

   private final Screen parent;
   private Tab activeTab = Tab.RENDER;

   private ModConfigScreen(Screen parent) {
      super(Component.literal("Explosion Overhaul Config"));
      this.parent = parent;
   }

   public static Screen create(Screen parent) {
      return new ModConfigScreen(parent);
   }

   @Override
   protected void init() {
      this.clearWidgets();

      int tabCount = Tab.values().length;
      int tabWidth = Math.min(115, Math.max(76, (this.width - 40) / tabCount - 4));
      int totalTabsWidth = tabCount * tabWidth + (tabCount - 1) * 4;
      int tabStartX = (this.width - totalTabsWidth) / 2;
      int tabY = 38;

      for (int i = 0; i < tabCount; i++) {
         Tab tab = Tab.values()[i];
         String label = tab == this.activeTab ? "[ " + tab.label + " ]" : tab.label;
         Button tabBtn = Button.builder(Component.literal(label), btn -> {
            this.activeTab = tab;
            this.init();
         }).bounds(tabStartX + i * (tabWidth + 4), tabY, tabWidth, 20).build();
         tabBtn.active = tab != this.activeTab;
         this.addRenderableWidget(tabBtn);
      }

      int colWidth = Math.min(185, Math.max(130, (this.width - 44) / 2));
      int gap = 8;
      int leftX = this.width / 2 - colWidth - gap / 2;
      int rightX = this.width / 2 + gap / 2;
      int startY = 66;
      int rowH = 22;

      switch (this.activeTab) {
         case RENDER -> this.initRenderTab(leftX, rightX, colWidth, startY, rowH);
         case CAMERA_WIND -> this.initCameraWindTab(leftX, rightX, colWidth, startY, rowH);
         case CONCUSSION -> this.initConcussionTab(leftX, rightX, colWidth, startY, rowH);
         case SERVER_AMBIENT -> this.initServerAmbientTab(leftX, rightX, colWidth, startY, rowH);
      }

      int doneWidth = 150;
      this.addRenderableWidget(
         Button.builder(Component.literal("Save & Done"), btn -> this.onClose())
            .bounds((this.width - doneWidth) / 2, this.height - 28, doneWidth, 20)
            .build()
      );
   }

   private void initRenderTab(int leftX, int rightX, int w, int y, int rowH) {
      this.addRenderableWidget(
         CycleButton.<Config.Client.ParticleRenderMode>builder(
               mode -> Component.literal(mode.name()),
               Config.CLIENT.particleRenderMode.get()
            )
            .withValues(Config.Client.ParticleRenderMode.values())
            .create(leftX, y, w, 20, Component.literal("Particle Mode"), (btn, val) -> Config.CLIENT.particleRenderMode.set(val))
      );
      this.addRenderableWidget(
         CycleButton.<Config.Client.GlowTextureQuality>builder(
               q -> Component.literal(q == Config.Client.GlowTextureQuality.QUALITY_256 ? "256px" : "64px"),
               Config.CLIENT.glowTextureQuality.get()
            )
            .withValues(Config.Client.GlowTextureQuality.values())
            .create(rightX, y, w, 20, Component.literal("Glow Quality"), (btn, val) -> Config.CLIENT.glowTextureQuality.set(val))
      );

      this.addToggle(leftX, y + rowH, w, "Explosion Particles", Config.CLIENT.enableExplosionParticles);
      this.addToggle(rightX, y + rowH, w, "Plasma Particles", Config.CLIENT.enablePlasmaParticles);

      this.addToggle(leftX, y + rowH * 2, w, "Plasma Smoke Trail", Config.CLIENT.enablePlasmaSmokeTrail);
      this.addToggle(rightX, y + rowH * 2, w, "Line Sparks", Config.CLIENT.enableLineSparks);

      this.addToggle(leftX, y + rowH * 3, w, "Flash Effect", Config.CLIENT.enableFlashEffect);
      this.addToggle(rightX, y + rowH * 3, w, "Shockwave Effect", Config.CLIENT.enableShockwaveEffect);

      this.addToggle(leftX, y + rowH * 4, w, "Ground Dust", Config.CLIENT.enableGroundDustEffect);
      this.addToggle(rightX, y + rowH * 4, w, "Ground Mist", Config.CLIENT.enableGroundMistEffect);

      this.addSlider(leftX, y + rowH * 5, w, "Particle Scale", 0.25, 3.0, Config.CLIENT.particleSizeScale.get(), Config.CLIENT.particleSizeScale::set);
      this.addSlider(rightX, y + rowH * 5, w, "Flash Opacity", 0.0, 1.0, Config.CLIENT.flashMaxOpacity.get(), Config.CLIENT.flashMaxOpacity::set);

      this.addSlider(leftX, y + rowH * 6, w, "Sparks Mult", 0.1, 3.0, Config.CLIENT.lineSparkAmountMultiplier.get(), Config.CLIENT.lineSparkAmountMultiplier::set);
      this.addSlider(rightX, y + rowH * 6, w, "Dust Quality", 0.2, 2.0, Config.CLIENT.groundDustQuality.get(), Config.CLIENT.groundDustQuality::set);
   }

   private void initCameraWindTab(int leftX, int rightX, int w, int y, int rowH) {
      this.addToggle(leftX, y, w, "Camera Shake", Config.CLIENT.enableCameraShake);
      this.addSlider(rightX, y, w, "Shake Amp", 0.0, 3.0, Config.CLIENT.cameraShakeAmplifier.get(), Config.CLIENT.cameraShakeAmplifier::set);

      this.addToggle(leftX, y + rowH, w, "Wind Effect", Config.CLIENT.enableWindEffect);
      this.addSlider(rightX, y + rowH, w, "Wind Speed", 0.1, 3.0, Config.CLIENT.windSpeedMultiplier.get(), Config.CLIENT.windSpeedMultiplier::set);

      this.addToggle(leftX, y + rowH * 2, w, "Show Wind Controls", Config.CLIENT.showWindControls);
      this.addSlider(rightX, y + rowH * 2, w, "Wind Opacity", 0.0, 1.0, Config.CLIENT.windVisualizationOpacity.get(), Config.CLIENT.windVisualizationOpacity::set);
   }

   private void initConcussionTab(int leftX, int rightX, int w, int y, int rowH) {
      this.addToggle(leftX, y, w, "Enable Concussion", Config.CLIENT.enableConcussion);
      this.addToggle(rightX, y, w, "Heartbeat Pulse", Config.CLIENT.enableHeartbeatPulse);

      this.addToggle(leftX, y + rowH, w, "Camera Sway", Config.CLIENT.enableCameraSway);
      this.addToggle(rightX, y + rowH, w, "Deafness Audio", Config.CLIENT.enableDeafness);

      this.addToggle(leftX, y + rowH * 2, w, "Low-Pass Audio", Config.CLIENT.enableLowPass);
      this.addToggle(rightX, y + rowH * 2, w, "Heartbeat HUD", Config.CLIENT.showHeartbeatHUD);

      this.addSlider(leftX, y + rowH * 3, w, "Duration Mult", 0.1, 3.0, Config.CLIENT.concussionDurationMultiplier.get(), Config.CLIENT.concussionDurationMultiplier::set);
      this.addSlider(rightX, y + rowH * 3, w, "Chance Mult", 0.0, 3.0, Config.CLIENT.concussionChanceMultiplier.get(), Config.CLIENT.concussionChanceMultiplier::set);

      this.addSlider(leftX, y + rowH * 4, w, "Sway Intensity", 0.0, 3.0, Config.CLIENT.cameraSwayIntensity.get(), Config.CLIENT.cameraSwayIntensity::set);
      this.addSlider(rightX, y + rowH * 4, w, "Deafness Chance", 0.0, 3.0, Config.CLIENT.deafnessChanceMultiplier.get(), Config.CLIENT.deafnessChanceMultiplier::set);

      this.addSlider(leftX, y + rowH * 5, w, "LowPass Chance", 0.0, 3.0, Config.CLIENT.lowPassChanceMultiplier.get(), Config.CLIENT.lowPassChanceMultiplier::set);
   }

   private void initServerAmbientTab(int leftX, int rightX, int w, int y, int rowH) {
      this.addToggle(leftX, y, w, "Adv. Sound Speed", Config.COMMON.enableAdvancedSoundSpeed);
      this.addToggle(rightX, y, w, "Player Shake", Config.COMMON.enablePlayerShake);

      this.addSlider(leftX, y + rowH, w, "Player Shake Amp", 0.0, 3.0, Config.COMMON.playerShakeAmplifier.get(), Config.COMMON.playerShakeAmplifier::set);
      this.addToggle(rightX, y + rowH, w, "Entity Clustering", Config.COMMON.enableExplosionClustering);

      this.addToggle(leftX, y + rowH * 2, w, "Ambient Explosions", Config.COMMON.ambient.enableAmbientExplosions);
      this.addSlider(
         rightX,
         y + rowH * 2,
         w,
         "Max Ambient Power",
         4.0,
         120.0,
         Config.COMMON.ambient.maxAmbientExplosionPower.get(),
         Config.COMMON.ambient.maxAmbientExplosionPower::set
      );

      this.addToggle(leftX, y + rowH * 3, w, "Surface Ambient SFX", Config.COMMON.ambient.soundTypes.enableSurfaceSounds);
      this.addToggle(rightX, y + rowH * 3, w, "Cave Ambient SFX", Config.COMMON.ambient.soundTypes.enableCaveSounds);
   }

   private void addToggle(int x, int y, int w, String label, Config.TrackedValue<Boolean> option) {
      this.addRenderableWidget(
         CycleButton.onOffBuilder(option.get()).create(x, y, w, 20, Component.literal(label), (btn, val) -> option.set(val))
      );
   }

   private void addSlider(int x, int y, int w, String label, double min, double max, double initial, DoubleConsumer setter) {
      double clamped = Math.max(min, Math.min(max, initial));
      double normalized = (clamped - min) / (max - min);
      this.addRenderableWidget(new ConfigSlider(x, y, w, 20, label, min, max, normalized, setter));
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
      graphics.centeredText(this.font, this.title, this.width / 2, 10, 0xFFFFFFFF);
      graphics.centeredText(
         this.font,
         Component.literal("Block breaking & block modification are disabled"),
         this.width / 2,
         22,
         0xFFFFAA55
      );
   }

   @Override
   public void onClose() {
      Config.save();
      Minecraft.getInstance().gui.setScreen(this.parent);
   }

   private static final class ConfigSlider extends AbstractSliderButton {
      private final String label;
      private final double min;
      private final double max;
      private final DoubleConsumer setter;

      private ConfigSlider(int x, int y, int w, int h, String label, double min, double max, double initialNormalized, DoubleConsumer setter) {
         super(x, y, w, h, Component.empty(), initialNormalized);
         this.label = label;
         this.min = min;
         this.max = max;
         this.setter = setter;
         this.updateMessage();
      }

      private double currentRealValue() {
         return this.min + this.value * (this.max - this.min);
      }

      @Override
      protected void updateMessage() {
         double rounded = Math.round(this.currentRealValue() * 100.0) / 100.0;
         this.setMessage(Component.literal(this.label + ": " + String.format(Locale.ROOT, "%.2f", rounded)));
      }

      @Override
      protected void applyValue() {
         double rounded = Math.round(this.currentRealValue() * 100.0) / 100.0;
         this.setter.accept(rounded);
      }
   }
}
