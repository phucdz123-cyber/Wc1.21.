package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.world.entity.animal.chicken.Chicken;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Chicken.class)
public abstract class ChickenMixin {
   @Inject(method = "tickMovement", at = @At("HEAD"))
   private void wildcards$layDiamond(CallbackInfo ci) {
      EffectHooks.chickenTick((Chicken)this);
   }
}
