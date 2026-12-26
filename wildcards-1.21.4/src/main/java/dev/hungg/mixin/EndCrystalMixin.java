package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EndCrystal.class)
public abstract class EndCrystalMixin {
   @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
   private void wildcards$soak(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
      if (EffectHooks.soaksCrystalHit((EndCrystal)this, level, source)) {
         cir.setReturnValue(true);
      }
   }
}
