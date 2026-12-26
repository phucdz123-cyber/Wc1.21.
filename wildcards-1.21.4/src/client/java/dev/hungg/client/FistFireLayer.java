package dev.hungg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;

public final class FistFireLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
   public FistFireLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
      super(parent);
   }

   public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, AvatarRenderState state, float yRot, float xRot) {
      if (FistFire.active() && !state.isInvisible) {
         for (HumanoidArm arm : HumanoidArm.values()) {
            ItemStackRenderState item = arm == HumanoidArm.RIGHT ? state.rightHandItemState : state.leftHandItemState;
            poseStack.pushPose();
            ((PlayerModel)this.getParentModel()).translateToHand(state, arm, poseStack);
            if (item.isEmpty()) {
               poseStack.translate(0.0F, 0.5F, 0.0F);
               FistFire.draw(poseStack, collector, 0.6F);
            } else {
               poseStack.rotateDegrees(Axis.XP, -90.0F);
               poseStack.rotateDegrees(Axis.YP, 180.0F);
               poseStack.translate((arm == HumanoidArm.LEFT ? -1 : 1) / 16.0F, 0.125F, -0.625F);
               FistFire.drawAround(poseStack, collector, item);
            }

            poseStack.popPose();
         }
      }
   }
}
