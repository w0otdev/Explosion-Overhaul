package com.vinlanx.explosionoverhaul.mixin;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public class ExplosionOverhaulMixinPlugin implements IMixinConfigPlugin {
   private static boolean hasSoundPhysics;

   @Override
   public void onLoad(String mixinPackage) {
      try {
         Class.forName("com.sonicether.soundphysics.SoundPhysics", false, ExplosionOverhaulMixinPlugin.class.getClassLoader());
         hasSoundPhysics = true;
      } catch (Throwable t) {
         hasSoundPhysics = false;
      }
   }

   @Override
   public String getRefMapperConfig() {
      return null;
   }

   @Override
   public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
      if (mixinClassName.endsWith(".SoundPhysicsEnvironmentMixin")) {
         return hasSoundPhysics;
      }
      return true;
   }

   @Override
   public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
   }

   @Override
   public List<String> getMixins() {
      return null;
   }

   @Override
   public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }

   @Override
   public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
   }
}
