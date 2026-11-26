package com.vinlanx.explosionoverhaul;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.vehicle.minecart.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class ExplosionClusterHandler {
   public static float calculateClusteredPower(Level level, Vec3 explosionPos, float initialPower) {
      if (!Config.COMMON.enableExplosionClustering.get()) {
         return initialPower;
      }

      double searchRadius = getSearchRadius(initialPower);
      AABB searchBox = new AABB(
         explosionPos.x - searchRadius,
         explosionPos.y - searchRadius,
         explosionPos.z - searchRadius,
         explosionPos.x + searchRadius,
         explosionPos.y + searchRadius,
         explosionPos.z + searchRadius
      );
      List<PrimedTnt> tntEntities = level.getEntitiesOfClass(PrimedTnt.class, searchBox);
      List<Creeper> creepers = level.getEntitiesOfClass(Creeper.class, searchBox);
      List<AbstractMinecart> minecarts = level.getEntitiesOfClass(AbstractMinecart.class, searchBox);

      boolean hasTntMinecart = minecarts.stream().anyMatch(c -> c.getType() == EntityTypes.TNT_MINECART);
      if (tntEntities.isEmpty() && creepers.isEmpty() && !hasTntMinecart) {
         return initialPower;
      }

      List<ExplosionSource> sources = new ArrayList<>();
      sources.add(new ExplosionSource(explosionPos, initialPower));

      for (PrimedTnt tnt : tntEntities) {
         if (!tnt.position().equals(explosionPos)) {
            sources.add(new ExplosionSource(tnt.position(), 4.0F));
         }
      }

      for (Creeper creeper : creepers) {
         if (!creeper.position().equals(explosionPos)) {
            sources.add(new ExplosionSource(creeper.position(), 3.0F));
         }
      }

      for (AbstractMinecart cart : minecarts) {
         if (cart.getType() == EntityTypes.TNT_MINECART && !cart.position().equals(explosionPos)) {
            sources.add(new ExplosionSource(cart.position(), 4.0F));
         }
      }

      ExplosionSource mainSource = sources.stream().max((a, b) -> Float.compare(a.power, b.power)).orElse(sources.get(0));
      float totalPower = mainSource.power;

      for (ExplosionSource source : sources) {
         if (source != mainSource) {
            totalPower += getPowerAddition(source.power);
         }
      }

      for (PrimedTnt tnt : tntEntities) {
         if (!tnt.position().equals(explosionPos)) {
            tnt.discard();
         }
      }

      for (Creeper creeper : creepers) {
         if (!creeper.position().equals(explosionPos)) {
            creeper.discard();
         }
      }

      for (AbstractMinecart cart : minecarts) {
         if (cart.getType() == EntityTypes.TNT_MINECART && !cart.position().equals(explosionPos)) {
            cart.discard();
         }
      }

      // Note: TNT blocks in the world are intentionally NOT scanned or removed
      // because block breaking and block modification are disabled.

      float maxPower = Config.COMMON.maxClusterPower.get().floatValue();
      return Math.min(totalPower, maxPower);
   }

   private static double getSearchRadius(float power) {
      if (power <= 4.0F) {
         return 3.0;
      } else if (power <= 10.0F) {
         return 5.0;
      } else if (power <= 25.0F) {
         return 10.0;
      } else {
         return power <= 35.0F ? 14.0 : 20.0;
      }
   }

   private static float getPowerAddition(float power) {
      if (power <= 4.0F) {
         return 2.0F;
      } else if (power <= 10.0F) {
         return 5.0F;
      } else if (power <= 25.0F) {
         return 10.0F;
      } else {
         return 15.0F;
      }
   }

   private static class ExplosionSource {
      final Vec3 position;
      final float power;

      ExplosionSource(Vec3 position, float power) {
         this.position = position;
         this.power = power;
      }
   }
}
