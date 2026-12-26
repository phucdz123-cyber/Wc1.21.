package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MerchantOffer.class)
public abstract class MerchantOfferMixin {
   @Inject(method = "increaseUses", at = @At("HEAD"), cancellable = true)
   private void wildcards$neverRunsOut(CallbackInfo ci) {
      if (EffectHooks.infiniteStock()) {
         ci.cancel();
      }
   }
}
