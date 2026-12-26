/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.renderer.entity.EnderDragonRenderer
 *  net.minecraft.client.renderer.entity.state.EnderDragonRenderState
 *  net.minecraft.world.entity.boss.enderdragon.EnderDragon
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import net.minecraft.client.renderer.entity.EnderDragonRenderer;
import net.minecraft.client.renderer.entity.state.EnderDragonRenderState;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={EnderDragonRenderer.class})
public abstract class EnderDragonRendererMixin {
    @Inject(method={"extractRenderState(Lnet/minecraft/world/entity/boss/enderdragon/EnderDragon;Lnet/minecraft/client/renderer/entity/state/EnderDragonRenderState;F)V"}, at={@At(value="TAIL")})
    private void wildcards$noFlap(EnderDragon entity, EnderDragonRenderState state, float partialTicks, CallbackInfo ci) {
        if (ClientRun.has("wildcards:stillness")) {
            state.flapTime = 0.0f;
            state.ageInTicks = 0.0f;
        }
    }
}

