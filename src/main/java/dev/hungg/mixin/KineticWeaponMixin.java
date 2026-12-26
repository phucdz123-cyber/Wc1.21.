/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.component.KineticWeapon
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.KineticWeapon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={KineticWeapon.class})
public abstract class KineticWeaponMixin {
    @Inject(method={"damageEntities"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$noCharge(ItemStack stack, int ticksRemaining, LivingEntity user, EquipmentSlot slot, CallbackInfo ci) {
        if (EffectHooks.blocksSpearCharge(user)) {
            ci.cancel();
        }
    }

    @Inject(method={"makeSound"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$noStartSound(Entity causer, CallbackInfo ci) {
        LivingEntity user;
        if (causer instanceof LivingEntity && EffectHooks.blocksSpearCharge(user = (LivingEntity)causer)) {
            ci.cancel();
        }
    }
}

