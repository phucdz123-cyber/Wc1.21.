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

@Mixin(KineticWeapon.class)
public abstract class KineticWeaponMixin {
   @Inject(method = "damageEntities", at = @At("HEAD"), cancellable = true)
   private void wildcards$noCharge(ItemStack stack, int ticksRemaining, LivingEntity user, EquipmentSlot slot, CallbackInfo ci) {
      if (EffectHooks.blocksSpearCharge(user)) {
         ci.cancel();
      }
   }

   @Inject(method = "makeSound", at = @At("HEAD"), cancellable = true)
   private void wildcards$noStartSound(Entity causer, CallbackInfo ci) {
      if (causer instanceof LivingEntity user && EffectHooks.blocksSpearCharge(user)) {
         ci.cancel();
      }
   }
}
