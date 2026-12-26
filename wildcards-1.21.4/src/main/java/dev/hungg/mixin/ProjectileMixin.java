package dev.hungg.mixin;

import dev.hungg.effect.DragonBarrage;
import dev.hungg.effect.EffectHooks;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
public abstract class ProjectileMixin {
   @ModifyVariable(method = "getMovementToShoot", at = @At("HEAD"), argsOnly = true, ordinal = 1)
   private float wildcards$spread(float uncertainty) {
      return EffectHooks.modifySpread(((Projectile)this).getOwner(), uncertainty);
   }

   @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
   private void wildcards$fireballsSkipTheDragon(Entity target, CallbackInfoReturnable<Boolean> cir) {
      if (DragonBarrage.passesThrough((Projectile)this, target)) {
         cir.setReturnValue(false);
      }
   }
}
