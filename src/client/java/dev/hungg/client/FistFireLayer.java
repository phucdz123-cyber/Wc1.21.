/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.vertex.PoseStack
 *  com.mojang.math.Axis
 *  net.minecraft.client.model.player.PlayerModel
 *  net.minecraft.client.renderer.SubmitNodeCollector
 *  net.minecraft.client.renderer.entity.RenderLayerParent
 *  net.minecraft.client.renderer.entity.layers.RenderLayer
 *  net.minecraft.client.renderer.entity.state.AvatarRenderState
 *  net.minecraft.client.renderer.item.ItemStackRenderState
 *  net.minecraft.world.entity.HumanoidArm
 */
package dev.hungg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.hungg.client.FistFire;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.HumanoidArm;

public final class FistFireLayer
extends RenderLayer<AvatarRenderState, PlayerModel> {
    public FistFireLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    public void submit(PoseStack poseStack, SubmitNodeCollector collector, int lightCoords, AvatarRenderState state, float yRot, float xRot) {
        if (!FistFire.active() || state.isInvisible) {
            return;
        }
        for (HumanoidArm arm : HumanoidArm.values()) {
            ItemStackRenderState item = arm == HumanoidArm.RIGHT ? state.rightHandItemState : state.leftHandItemState;
            poseStack.pushPose();
            ((PlayerModel)this.getParentModel()).translateToHand(state, arm, poseStack);
            if (item.isEmpty()) {
                poseStack.translate(0.0f, 0.5f, 0.0f);
                FistFire.draw(poseStack, collector, 0.6f);
            } else {
                poseStack.rotateDegrees(Axis.XP, -90.0f);
                poseStack.rotateDegrees(Axis.YP, 180.0f);
                poseStack.translate((float)(arm == HumanoidArm.LEFT ? -1 : 1) / 16.0f, 0.125f, -0.625f);
                FistFire.drawAround(poseStack, collector, item);
            }
            poseStack.popPose();
        }
    }
}

