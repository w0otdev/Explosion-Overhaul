package com.vinlanx.explosionoverhaul.mixin;

import com.vinlanx.explosionoverhaul.client.Blur;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererBlurMixin {
   @Inject(method = "applyPostEffects()V", at = @At("TAIL"))
   private void explosionoverhaul$applyConcussionBlur(CallbackInfo ci) {
      Blur.render();
   }
}
