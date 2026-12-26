/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.wrapoperation.Operation
 *  com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
 *  net.minecraft.world.effect.MobEffects
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.level.gamerules.GameRule
 *  net.minecraft.world.level.gamerules.GameRules
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package dev.hungg.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.hungg.effect.EffectHooks;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={Player.class})
public abstract class PlayerMixin {
    @WrapOperation(method={"dropEquipment", "getBaseExperienceReward"}, at={@At(value="INVOKE", target="Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;")})
    private Object wildcards$keepInventory(GameRules rules, GameRule<?> rule, Operation<Object> original) {
        if (rule == GameRules.KEEP_INVENTORY && EffectHooks.keepInventory()) {
            return Boolean.TRUE;
        }
        return original.call(new Object[]{rules, rule});
    }

    @Inject(method={"canGlide"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$glideWithoutWings(CallbackInfoReturnable<Boolean> cir) {
        Player self = (Player)this;
        if (!(!EffectHooks.gliderActive() || self.getAbilities().flying || self.onGround() || self.isPassenger() || self.hasEffect(MobEffects.LEVITATION))) {
            cir.setReturnValue((Object)true);
        }
    }
}

