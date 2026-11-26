package com.vinlanx.explosionoverhaul.mixin;

import com.vinlanx.explosionoverhaul.ServerExplosionHandler;
import com.vinlanx.explosionoverhaul.api.IExplosionPower;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerExplosion.class)
public abstract class ExplosionMixin implements IExplosionPower {
   @Shadow
   @Final
   private ServerLevel level;

   @Shadow
   @Final
   private float radius;

   @Unique
   private float explosionPowerOverride = Float.NaN;

   @Inject(method = "explode()I", at = @At("HEAD"))
   private void onExplodeHead(CallbackInfoReturnable<Integer> cir) {
      ServerExplosionHandler.handleExplosion(this.level, (ServerExplosion)(Object)this);
   }

   @Inject(method = "calculateExplodedPositions()Ljava/util/List;", at = @At("HEAD"), cancellable = true)
   private void disableBlockSelection(CallbackInfoReturnable<List<BlockPos>> cir) {
      cir.setReturnValue(List.of());
   }

   @Inject(method = "interactWithBlocks(Ljava/util/List;)V", at = @At("HEAD"), cancellable = true)
   private void disableBlockInteraction(List<BlockPos> blocks, CallbackInfo ci) {
      ci.cancel();
   }

   @Inject(method = "createFire(Ljava/util/List;)V", at = @At("HEAD"), cancellable = true)
   private void disableFirePlacement(List<BlockPos> blocks, CallbackInfo ci) {
      ci.cancel();
   }

   @Override
   public float getPower() {
      return Float.isNaN(this.explosionPowerOverride) ? this.radius : this.explosionPowerOverride;
   }

   @Override
   public void setPower(float power) {
      this.explosionPowerOverride = power;
   }
}
