package com.vinlanx.explosionoverhaul.test;

import com.vinlanx.explosionoverhaul.Config;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.pig.Pig;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public class NoBlockModificationGameTest {
   @GameTest
   public void explosionPreservesAllBlocksAndCreatesNoFire(GameTestHelper helper) {
      for (int x = 0; x <= 4; x++) {
         for (int z = 0; z <= 4; z++) {
            helper.setBlock(x, 1, z, Blocks.STONE);
         }
      }

      BlockPos dirtPos = new BlockPos(1, 2, 2);
      BlockPos glassPos = new BlockPos(3, 2, 2);
      BlockPos dripstonePos = new BlockPos(2, 2, 1);
      BlockPos lampPos = new BlockPos(2, 2, 3);
      BlockPos tntPos = new BlockPos(1, 2, 1);
      BlockPos stoneSamplePos = new BlockPos(2, 1, 2);

      helper.setBlock(dirtPos, Blocks.DIRT);
      helper.setBlock(glassPos, Blocks.GLASS);
      helper.setBlock(dripstonePos, Blocks.POINTED_DRIPSTONE);
      helper.setBlock(lampPos, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(RedstoneLampBlock.LIT, true));
      helper.setBlock(tntPos, Blocks.TNT);

      Pig pig = helper.spawnWithNoFreeWill(EntityTypes.PIG, new Vec3(2.5, 2.0, 2.5));
      float initialHealth = pig.getHealth();

      ServerLevel level = helper.getLevel();
      BlockPos absCenter = helper.absolutePos(new BlockPos(2, 2, 2));
      double cx = absCenter.getX() + 0.5;
      double cy = absCenter.getY() + 0.5;
      double cz = absCenter.getZ() + 0.5;

      level.explode(null, cx, cy, cz, 6.0F, true, Level.ExplosionInteraction.TNT);
      level.explode(null, cx, cy, cz, 5.0F, true, Level.ExplosionInteraction.MOB);
      level.explode(null, cx, cy, cz, 5.0F, true, Level.ExplosionInteraction.BLOCK);

      helper.runAfterDelay(5, () -> {
         helper.assertBlockPresent(Blocks.STONE, stoneSamplePos);
         helper.assertBlockPresent(Blocks.DIRT, dirtPos);
         helper.assertBlockPresent(Blocks.GLASS, glassPos);
         helper.assertBlockPresent(Blocks.POINTED_DRIPSTONE, dripstonePos);
         helper.assertBlockPresent(Blocks.TNT, tntPos);
         helper.assertBlockState(
            lampPos,
            state -> state.is(Blocks.REDSTONE_LAMP) && Boolean.TRUE.equals(state.getValue(RedstoneLampBlock.LIT)),
            state -> net.minecraft.network.chat.Component.literal("Expected lit Redstone Lamp to stay unchanged, got " + state)
         );

         for (int dx = -3; dx <= 3; dx++) {
            for (int dy = -2; dy <= 4; dy++) {
               for (int dz = -3; dz <= 3; dz++) {
                  BlockPos rel = new BlockPos(2 + dx, 2 + dy, 2 + dz);
                  BlockState state = helper.getBlockState(rel);
                  helper.assertFalse(
                     state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE),
                     "Explosion must not place fire at " + rel + " (found " + state + ")"
                  );
               }
            }
         }

         helper.assertTrue(
            !pig.isAlive() || pig.getHealth() < initialHealth,
            "Expected explosion to still damage entities (health=" + pig.getHealth() + ", initial=" + initialHealth + ")"
         );
         helper.succeed();
      });
   }

   @GameTest
   public void configForcesBlockModificationDisabled(GameTestHelper helper) {
      Config.COMMON.enableCraterDestruction.set(true);
      Config.COMMON.enableFallingBlocks.set(true);
      Config.COMMON.enableGlassBreaking.set(true);
      Config.COMMON.enableLampFlicker.set(true);
      Config.COMMON.enableDripstoneFalling.set(true);
      Config.save();

      helper.assertFalse(Config.COMMON.enableCraterDestruction.get(), "enableCraterDestruction must stay false");
      helper.assertFalse(Config.COMMON.enableFallingBlocks.get(), "enableFallingBlocks must stay false");
      helper.assertFalse(Config.COMMON.enableGlassBreaking.get(), "enableGlassBreaking must stay false");
      helper.assertFalse(Config.COMMON.enableLampFlicker.get(), "enableLampFlicker must stay false");
      helper.assertFalse(Config.COMMON.enableDripstoneFalling.get(), "enableDripstoneFalling must stay false");
      helper.assertFalse(Config.COMMON.scan.enableBlockIndexing.get(), "enableBlockIndexing must stay false");
      helper.succeed();
   }
}
