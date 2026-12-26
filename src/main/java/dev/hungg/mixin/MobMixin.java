/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.Mob
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.ModifyVariable
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import dev.hungg.effect.Stagger;
import dev.hungg.effect.types.CreeperFireworksEffect;
import dev.hungg.effect.types.WitherPowerEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={Mob.class})
public abstract class MobMixin {
    @Inject(method={"isEffectiveAi"}, at={@At(value="RETURN")}, cancellable=true)
    private void wildcards$staggered(CallbackInfoReturnable<Boolean> cir) {
        Mob self = (Mob)this;
        if (cir.getReturnValueZ() && (Stagger.isStaggered(self) || WitherPowerEffect.busy(self) || CreeperFireworksEffect.busy(self))) {
            cir.setReturnValue((Object)false);
        }
    }

    @ModifyVariable(method={"setTarget"}, at={@At(value="HEAD")}, argsOnly=true)
    private LivingEntity wildcards$filterTarget(LivingEntity target) {
        return EffectHooks.filterTarget((Mob)this, target);
    }
}

