/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.wrapoperation.Operation
 *  com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
 *  net.minecraft.util.Mth
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.projectile.arrow.AbstractArrow
 *  net.minecraft.world.phys.BlockHitResult
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.hungg.effect.EffectHooks;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={AbstractArrow.class})
public abstract class AbstractArrowMixin {
    @Shadow
    private double baseDamage;

    @WrapOperation(method={"onHitEntity"}, at={@At(value="INVOKE", target="Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z")})
    private boolean wildcards$hitEntity(Entity target, DamageSource source, float damage, Operation<Boolean> original) {
        boolean hurt = (Boolean)original.call(new Object[]{target, source, Float.valueOf(damage)});
        AbstractArrow self = (AbstractArrow)this;
        if (hurt) {
            EffectHooks.arrowHit(self, target, self.position(), damage);
        }
        return hurt;
    }

    @Inject(method={"onHitBlock"}, at={@At(value="HEAD")})
    private void wildcards$hitBlock(BlockHitResult hit, CallbackInfo ci) {
        AbstractArrow self = (AbstractArrow)this;
        float speed = (float)self.getDeltaMovement().length();
        int damage = Mth.ceil((double)Mth.clamp((double)((double)speed * this.baseDamage), (double)0.0, (double)2.147483647E9));
        EffectHooks.arrowHit(self, null, hit.getLocation(), damage);
    }
}

