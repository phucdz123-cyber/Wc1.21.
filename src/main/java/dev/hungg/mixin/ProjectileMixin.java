/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.projectile.Projectile
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.ModifyVariable
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package dev.hungg.mixin;

import dev.hungg.effect.DragonBarrage;
import dev.hungg.effect.EffectHooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={Projectile.class})
public abstract class ProjectileMixin {
    @ModifyVariable(method={"getMovementToShoot"}, at={@At(value="HEAD")}, argsOnly=true, ordinal=1)
    private float wildcards$spread(float uncertainty) {
        return EffectHooks.modifySpread(((Projectile)this).getOwner(), uncertainty);
    }

    @Inject(method={"canHitEntity"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$fireballsSkipTheDragon(Entity target, CallbackInfoReturnable<Boolean> cir) {
        if (DragonBarrage.passesThrough((Entity)((Projectile)this), target)) {
            cir.setReturnValue((Object)false);
        }
    }
}

