/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.attribute.BedRule
 *  net.minecraft.world.attribute.BedRule$Rule
 *  net.minecraft.world.level.Level
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={BedRule.class})
public abstract class BedRuleMixin {
    @Shadow
    public abstract BedRule.Rule canSleep();

    @Inject(method={"canSleep(Lnet/minecraft/world/level/Level;)Z"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$sleepByDay(Level level, CallbackInfoReturnable<Boolean> cir) {
        if (this.canSleep() == BedRule.Rule.WHEN_DARK && EffectHooks.sleepAnytime()) {
            cir.setReturnValue((Object)true);
        }
    }
}

