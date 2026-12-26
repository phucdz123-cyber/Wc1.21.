package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.entity.player.HungerManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(HungerManager.class)
public abstract class FoodDataMixin {
    @ModifyVariable(method = "addExhaustion", at = @At("HEAD"), argsOnly = true)
    private float wildcards$modifyExhaustion(float amount) {
        return EffectHooks.modifyExhaustion(amount);
    }

    @ModifyVariable(method = "add", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int wildcards$modifyFood(int food) {
        return EffectHooks.modifyFood(food);
    }

    @ModifyVariable(method = "add", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float wildcards$modifySaturation(float saturation) {
        return EffectHooks.modifySaturation(saturation);
    }
}
