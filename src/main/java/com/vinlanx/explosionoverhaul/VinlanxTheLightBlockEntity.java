package com.vinlanx.explosionoverhaul;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class VinlanxTheLightBlockEntity extends BlockEntity {
   public VinlanxTheLightBlockEntity(BlockPos pos, BlockState state) {
      super(ModBlockEntities.VINLANX_THE_LIGHT.get(), pos, state);
   }
}
