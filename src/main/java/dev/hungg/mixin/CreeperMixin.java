/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.entity.monster.Creeper
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.mixin;

import dev.hungg.effect.types.CreeperFireworksEffect;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={Creeper.class})
public abstract class CreeperMixin {
    @Inject(method={"explodeCreeper"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$fireworkShow(CallbackInfo ci) {
        if (CreeperFireworksEffect.launch((Creeper)this)) {
            ci.cancel();
        }
    }
}

