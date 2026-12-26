/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.renderer.entity.LivingEntityRenderer
 *  net.minecraft.client.renderer.entity.state.AvatarRenderState
 *  net.minecraft.client.renderer.entity.state.LivingEntityRenderState
 *  net.minecraft.world.entity.LivingEntity
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={LivingEntityRenderer.class})
public abstract class LivingEntityRendererMixin {
    @Inject(method={"extractRenderState"}, at={@At(value="TAIL")})
    private void wildcards$stiffWalk(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
        boolean avatar = state instanceof AvatarRenderState;
        if (avatar && ClientRun.has("wildcards:garou") || !avatar && ClientRun.has("wildcards:stillness")) {
            state.walkAnimationPos = 0.0f;
            state.walkAnimationSpeed = 0.0f;
        }
        if (!avatar && ClientRun.has("wildcards:stillness")) {
            state.ageInTicks = 0.0f;
        }
    }
}

