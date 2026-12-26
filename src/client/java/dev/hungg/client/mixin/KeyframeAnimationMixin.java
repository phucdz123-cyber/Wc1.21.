/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.animation.KeyframeAnimation
 *  net.minecraft.world.entity.AnimationState
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import net.minecraft.client.animation.KeyframeAnimation;
import net.minecraft.world.entity.AnimationState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={KeyframeAnimation.class})
public abstract class KeyframeAnimationMixin {
    @Inject(method={"apply(Lnet/minecraft/world/entity/AnimationState;FF)V"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$noKeyframes(AnimationState animationState, float currentTime, float speedFactor, CallbackInfo ci) {
        if (ClientRun.has("wildcards:stillness")) {
            ci.cancel();
        }
    }

    @Inject(method={"applyWalk"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$noWalkKeyframes(float animationPos, float animationSpeed, float speedFactor, float scaleFactor, CallbackInfo ci) {
        if (ClientRun.has("wildcards:stillness")) {
            ci.cancel();
        }
    }
}

