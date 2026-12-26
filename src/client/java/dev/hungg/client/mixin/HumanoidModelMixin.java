/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.model.HumanoidModel
 *  net.minecraft.client.renderer.entity.state.AvatarRenderState
 *  net.minecraft.client.renderer.entity.state.HumanoidRenderState
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={HumanoidModel.class})
public abstract class HumanoidModelMixin {
    private static final float HEAD_SCALE = 3.0f;

    @Inject(method={"setupAnim"}, at={@At(value="TAIL")})
    private void wildcards$bigHead(HumanoidRenderState state, CallbackInfo ci) {
        float scale;
        if (!(state instanceof AvatarRenderState)) {
            return;
        }
        HumanoidModel self = (HumanoidModel)this;
        self.head.xScale = scale = ClientRun.has("wildcards:big_head") ? 3.0f : 1.0f;
        self.head.yScale = scale;
        self.head.zScale = scale;
    }
}

