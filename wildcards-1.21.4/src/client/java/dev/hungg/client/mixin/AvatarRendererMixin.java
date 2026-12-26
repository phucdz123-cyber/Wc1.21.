package dev.hungg.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.hungg.client.FistFire;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {
   @Inject(method = "renderHand", at = @At("TAIL"))
   private void wildcards$fistFire(
      PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, Identifier skinTexture, ModelPart arm, boolean hasSleeve, CallbackInfo ci
   ) {
      if (FistFire.active()) {
         poseStack.pushPose();
         arm.translateAndRotate(poseStack);
         poseStack.translate(0.0F, 0.5F, 0.0F);
         FistFire.draw(poseStack, collector, 1.2F);
         poseStack.popPose();
      }
   }
}
