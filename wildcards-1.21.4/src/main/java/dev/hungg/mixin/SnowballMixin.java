package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.phys.EntityHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Snowball.class)
public abstract class SnowballMixin {
   @Inject(method = "onHitEntity", at = @At("HEAD"), cancellable = true)
   private void wildcards$emeraldHit(EntityHitResult hit, CallbackInfo ci) {
      if (EffectHooks.emeraldHit((Snowball)this, hit.getEntity())) {
         ci.cancel();
      }
   }
}
