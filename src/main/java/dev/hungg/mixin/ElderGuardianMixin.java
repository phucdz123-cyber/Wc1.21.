/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.entity.monster.ElderGuardian
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.Constant
 *  org.spongepowered.asm.mixin.injection.ModifyConstant
 */
package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.world.entity.monster.ElderGuardian;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(value={ElderGuardian.class})
public abstract class ElderGuardianMixin {
    @ModifyConstant(method={"customServerAiStep"}, constant={@Constant(intValue=1200, ordinal=0)})
    private int wildcards$curseInterval(int original) {
        return EffectHooks.elderCurseInterval(original);
    }

    @ModifyConstant(method={"customServerAiStep"}, constant={@Constant(intValue=1200, ordinal=1)})
    private int wildcards$curseRefresh(int original) {
        return EffectHooks.elderCurseRefresh(original);
    }
}

