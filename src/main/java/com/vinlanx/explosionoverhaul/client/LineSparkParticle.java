package com.vinlanx.explosionoverhaul.client;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

public class LineSparkParticle extends SingleQuadParticle {
   private final SpriteSet spriteSet;
   private float length;
   private float width;
   private final float initialLength;

   public LineSparkParticle(ClientLevel pLevel, double pX, double pY, double pZ, double pXSpeed, double pYSpeed, double pZSpeed, SpriteSet pSpriteSet) {
      super(pLevel, pX, pY, pZ, pXSpeed, pYSpeed, pZSpeed, pSpriteSet.get(0, 1));
      this.xd = pXSpeed;
      this.yd = pYSpeed;
      this.zd = pZSpeed;
      this.spriteSet = pSpriteSet;
      this.friction = 0.97F;
      this.gravity = 0.4F;
      this.lifetime = 250 + this.random.nextInt(150);
      float baseSize = (this.random.nextFloat() * 0.4F + 0.5F) * 1.2F;
      this.initialLength = baseSize;
      this.length = 0.1F;
      this.width = baseSize * 0.125F;
   }

   @Override
   public void tick() {
      super.tick();
      float lifeProgress = (float)this.age / Math.max(1, this.lifetime);
      float stretchFactor;
      if (lifeProgress < 0.2F) {
         float t = lifeProgress / 0.2F;
         stretchFactor = 1.0F - (1.0F - t) * (1.0F - t);
      } else if (lifeProgress < 0.7F) {
         stretchFactor = 1.0F;
      } else {
         float t = (lifeProgress - 0.7F) / 0.3F;
         stretchFactor = 1.0F - t * t;
      }

      stretchFactor = Mth.clamp(stretchFactor, 0.0F, 1.0F);
      float distanceScale = 1.0F;
      Minecraft mc = Minecraft.getInstance();
      if (mc.player != null) {
         double dist = Math.sqrt(mc.player.distanceToSqr(this.x, this.y, this.z));
         if (dist > 171.0) {
            distanceScale = 2.5F;
         } else if (dist > 141.0) {
            distanceScale = 2.2F;
         } else if (dist > 101.0) {
            distanceScale = 2.0F;
         } else if (dist > 71.0) {
            distanceScale = 1.7F;
         } else if (dist > 50.0) {
            distanceScale = 1.5F;
         }
      }

      this.length = Math.max(0.01F, this.initialLength * stretchFactor * distanceScale);
      this.width = this.initialLength * 0.125F * distanceScale;
      this.alpha = Mth.cos((float)this.age / Math.max(1, this.lifetime) * (float)Math.PI / 2.0F);
      if (this.onGround) {
         this.remove();
      }
   }

   @Override
   protected SingleQuadParticle.Layer getLayer() {
      return SingleQuadParticle.Layer.TRANSLUCENT;
   }

   @Override
   public void extract(QuadParticleRenderState state, Camera camera, float partialTicks) {
      if (this.alpha <= 0.0F) {
         return;
      }
      Vec3 velocity = new Vec3(this.xd, this.yd, this.zd);
      if (velocity.lengthSqr() < 1.0E-6) {
         return;
      }
      velocity = velocity.normalize();

      Vec3 camPos = camera.position();
      float bx = (float)(Mth.lerp(partialTicks, this.xo, this.x) - camPos.x());
      float by = (float)(Mth.lerp(partialTicks, this.yo, this.y) - camPos.y());
      float bz = (float)(Mth.lerp(partialTicks, this.zo, this.z) - camPos.z());

      Quaternionf quaternion = new Quaternionf();
      this.getFacingCameraMode().setRotation(quaternion, camera, partialTicks);

      int worldLight = this.getLightCoords(partialTicks);
      int fullBright = 15728880;
      int baseColor = ARGB.colorFromFloat(this.alpha, this.rCol, this.gCol, this.bCol);
      int emissiveColor = ARGB.colorFromFloat(this.alpha, 1.0F, 1.0F, 1.0F);

      TextureAtlasSprite baseSprite = this.sprite;
      TextureAtlasSprite emissiveSprite = this.spriteSet.get(1, 1);

      int segments = 6;
      for (int i = 0; i < segments; i++) {
         float t = (i / (float)(segments - 1)) - 0.5F;
         float ox = (float)(velocity.x * this.length * t);
         float oy = (float)(velocity.y * this.length * t);
         float oz = (float)(velocity.z * this.length * t);

         state.add(
            SingleQuadParticle.Layer.TRANSLUCENT,
            bx + ox, by + oy, bz + oz,
            quaternion.x, quaternion.y, quaternion.z, quaternion.w,
            this.width,
            baseSprite.getU0(), baseSprite.getU1(), baseSprite.getV0(), baseSprite.getV1(),
            baseColor, worldLight
         );
         state.add(
            SingleQuadParticle.Layer.TRANSLUCENT,
            bx + ox, by + oy, bz + oz,
            quaternion.x, quaternion.y, quaternion.z, quaternion.w,
            this.width,
            emissiveSprite.getU0(), emissiveSprite.getU1(), emissiveSprite.getV0(), emissiveSprite.getV1(),
            emissiveColor, fullBright
         );
      }
   }
}
