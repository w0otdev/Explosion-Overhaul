package com.vinlanx.explosionoverhaul.client;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.loader.api.FabricLoader;
import org.lwjgl.openal.AL10;

public class SoundPhysicsCompatibility {
   private static boolean sprLoaded = false;
   private static Method setEnvironmentMethod = null;
   private static final Map<Integer, SoundPhysicsCompatibility.SprParams> sourceParams = new ConcurrentHashMap<>();

   public static void init() {
      sprLoaded = FabricLoader.getInstance().isModLoaded("sound_physics_remastered");
      if (sprLoaded) {
         LowPassConcussionEffect.setCompatibilityMode(true);
         try {
            Class<?> sprClass = Class.forName("com.sonicether.soundphysics.SoundPhysics");
            setEnvironmentMethod = sprClass.getDeclaredMethod(
               "setEnvironment",
               int.class,
               float.class,
               float.class,
               float.class,
               float.class,
               float.class,
               float.class,
               float.class,
               float.class,
               float.class,
               float.class
            );
            setEnvironmentMethod.setAccessible(true);
         } catch (Throwable ignored) {
            setEnvironmentMethod = null;
         }
      }
   }

   public static boolean isCompatibilityEnabled() {
      return sprLoaded;
   }

   public static void cacheParams(int sourceID, float sg0, float sg1, float sg2, float sg3, float sc0, float sc1, float sc2, float sc3, float dc, float dg) {
      sourceParams.put(sourceID, new SoundPhysicsCompatibility.SprParams(sg0, sg1, sg2, sg3, sc0, sc1, sc2, sc3, dc, dg));
   }

   public static void onSourceStop(int sourceID) {
      sourceParams.remove(sourceID);
   }

   public static void reapplyDirectFilterParameters() {
      if (sprLoaded && setEnvironmentMethod != null && !sourceParams.isEmpty()) {
         sourceParams.entrySet().removeIf(entry -> {
            int id = entry.getKey();
            if (!AL10.alIsSource(id)) {
               return true;
            }
            SoundPhysicsCompatibility.SprParams p = entry.getValue();
            try {
               setEnvironmentMethod.invoke(null, id, p.sg0, p.sg1, p.sg2, p.sg3, p.sc0, p.sc1, p.sc2, p.sc3, p.dc, p.dg);
               return false;
            } catch (Throwable t) {
               return true;
            }
         });
      }
   }

   public static float combineGain(float sprGain) {
      return sprGain * LowPassConcussionEffect.getCurrentGainMultiplier();
   }

   public static float combineHF(float sprHF) {
      return Math.min(sprHF, LowPassConcussionEffect.getCurrentHfMultiplier());
   }

   private static class SprParams {
      final float sg0, sg1, sg2, sg3, sc0, sc1, sc2, sc3, dc, dg;

      SprParams(float sg0, float sg1, float sg2, float sg3, float sc0, float sc1, float sc2, float sc3, float dc, float dg) {
         this.sg0 = sg0;
         this.sg1 = sg1;
         this.sg2 = sg2;
         this.sg3 = sg3;
         this.sc0 = sc0;
         this.sc1 = sc1;
         this.sc2 = sc2;
         this.sc3 = sc3;
         this.dc = dc;
         this.dg = dg;
      }
   }
}
