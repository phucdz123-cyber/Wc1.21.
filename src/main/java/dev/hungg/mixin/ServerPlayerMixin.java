/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.wrapoperation.Operation
 *  com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.level.gamerules.GameRule
 *  net.minecraft.world.level.gamerules.GameRules
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 */
package dev.hungg.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.hungg.effect.EffectHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value={ServerPlayer.class})
public abstract class ServerPlayerMixin {
    @WrapOperation(method={"restoreFrom"}, at={@At(value="INVOKE", target="Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;")})
    private Object wildcards$keepInventory(GameRules rules, GameRule<?> rule, Operation<Object> original) {
        if (rule == GameRules.KEEP_INVENTORY && EffectHooks.keepInventory()) {
            return Boolean.TRUE;
        }
        return original.call(new Object[]{rules, rule});
    }
}

