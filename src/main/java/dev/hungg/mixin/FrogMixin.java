/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.animal.frog.Frog
 *  net.minecraft.world.entity.player.Player
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package dev.hungg.mixin;

import dev.hungg.effect.FrogTongue;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={Frog.class})
public abstract class FrogMixin {
    @Inject(method={"canEat"}, at={@At(value="HEAD")}, cancellable=true)
    private static void wildcards$playersAreFood(LivingEntity entity, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof Player && FrogTongue.active()) {
            cir.setReturnValue((Object)true);
        }
    }
}

