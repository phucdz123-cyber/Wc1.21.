/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.wrapoperation.Operation
 *  com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
 *  net.minecraft.util.RandomSource
 *  net.minecraft.world.entity.boss.enderdragon.phases.DragonHoldingPatternPhase
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 */
package dev.hungg.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.hungg.effect.WorldCurse;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonHoldingPatternPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value={DragonHoldingPatternPhase.class})
public abstract class DragonHoldingPatternPhaseMixin {
    @WrapOperation(method={"findNewTarget"}, at={@At(value="INVOKE", target="Lnet/minecraft/util/RandomSource;nextInt(I)I", ordinal=1), @At(value="INVOKE", target="Lnet/minecraft/util/RandomSource;nextInt(I)I", ordinal=2)})
    private int wildcards$strafeMore(RandomSource random, int bound, Operation<Integer> original) {
        int roll = (Integer)original.call(new Object[]{random, bound});
        try {
            return roll != 0 && WorldCurse.strafeMore(random) ? 0 : roll;
        }
        catch (RuntimeException e) {
            return roll;
        }
    }
}

