package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.projectile.FishingHook;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FishingHook.class)
public abstract class FishingHookMixin {
   @Shadow
   private int nibble;
   @Shadow
   private int timeUntilLured;
   @Shadow
   private int timeUntilHooked;

   @Inject(method = "catchingFish", at = @At("HEAD"))
   private void wildcards$fishComeAtOnce(BlockPos blockPos, CallbackInfo ci) {
      if (this.nibble <= 0 && EffectHooks.instantFishing()) {
         if (this.timeUntilHooked <= 0) {
            this.timeUntilLured = 1;
         } else if (this.timeUntilHooked > 60) {
            this.timeUntilHooked = 60;
         }
      }
   }
}
