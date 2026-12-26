package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class ItemUseAnimationMixin {
   @Inject(method = "getUseAnimation", at = @At("RETURN"), cancellable = true)
   private void wildcards$tridentPose(ItemStack stack, CallbackInfoReturnable<ItemUseAnimation> cir) {
      if (cir.getReturnValue() == ItemUseAnimation.SPEAR && ClientRun.has("wildcards:longinus")) {
         cir.setReturnValue(ItemUseAnimation.TRIDENT);
      }
   }
}
