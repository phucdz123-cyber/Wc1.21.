package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ProjectileWeaponItem.class)
public abstract class ProjectileWeaponItemMixin {
   @Inject(method = "useAmmo", at = @At("HEAD"), cancellable = true)
   private static void wildcards$freeArrow(
      ItemStack weapon, ItemStack projectile, LivingEntity holder, boolean forceInfinite, CallbackInfoReturnable<ItemStack> cir
   ) {
      if (!forceInfinite && EffectHooks.freeArrow(holder, projectile)) {
         ItemStack copy = projectile.copyWithCount(1);
         copy.set(DataComponents.INTANGIBLE_PROJECTILE, Unit.INSTANCE);
         cir.setReturnValue(copy);
      }
   }
}
