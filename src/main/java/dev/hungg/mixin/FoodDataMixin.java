/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.food.FoodData
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.ModifyVariable
 */
package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(value={FoodData.class})
public abstract class FoodDataMixin {
    @ModifyVariable(method={"addExhaustion"}, at={@At(value="HEAD")}, argsOnly=true)
    private float wildcards$modifyExhaustion(float amount) {
        return EffectHooks.modifyExhaustion(amount);
    }

    @ModifyVariable(method={"add"}, at={@At(value="HEAD")}, argsOnly=true, ordinal=0)
    private int wildcards$modifyFood(int food) {
        return EffectHooks.modifyFood(food);
    }

    @ModifyVariable(method={"add"}, at={@At(value="HEAD")}, argsOnly=true, ordinal=0)
    private float wildcards$modifySaturation(float saturation) {
        return EffectHooks.modifySaturation(saturation);
    }
}

