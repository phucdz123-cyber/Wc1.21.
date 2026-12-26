package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Consumable.class)
public abstract class ConsumableMixin {
   @Inject(method = "canConsume", at = @At("HEAD"), cancellable = true)
   private void wildcards$sandOnlyWithTheCurse(LivingEntity user, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
      if (stack.is(ItemTags.SAND) && !EffectHooks.sandEdible()) {
         cir.setReturnValue(false);
      }
   }
}
