package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.BedRule.Rule;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BedRule.class)
public abstract class BedRuleMixin {
   @Shadow
   public abstract Rule canSleep();

   @Inject(method = "canSleep(Lnet/minecraft/world/level/Level;)Z", at = @At("HEAD"), cancellable = true)
   private void wildcards$sleepByDay(Level level, CallbackInfoReturnable<Boolean> cir) {
      if (this.canSleep() == Rule.WHEN_DARK && EffectHooks.sleepAnytime()) {
         cir.setReturnValue(true);
      }
   }
}
