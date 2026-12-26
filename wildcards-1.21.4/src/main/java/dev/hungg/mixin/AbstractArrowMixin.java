package dev.hungg.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.hungg.effect.EffectHooks;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
   @Shadow
   private double baseDamage;

   @WrapOperation(
      method = "onHitEntity",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;hurtOrSimulate(Lnet/minecraft/world/damagesource/DamageSource;F)Z")
   )
   private boolean wildcards$hitEntity(Entity target, DamageSource source, float damage, Operation<Boolean> original) {
      boolean hurt = (Boolean)original.call(new Object[]{target, source, damage});
      AbstractArrow self = (AbstractArrow)this;
      if (hurt) {
         EffectHooks.arrowHit(self, target, self.position(), damage);
      }

      return hurt;
   }

   @Inject(method = "onHitBlock", at = @At("HEAD"))
   private void wildcards$hitBlock(BlockHitResult hit, CallbackInfo ci) {
      AbstractArrow self = (AbstractArrow)this;
      float speed = (float)self.getDeltaMovement().length();
      int damage = Mth.ceil(Mth.clamp(speed * this.baseDamage, 0.0, 2.147483647E9));
      EffectHooks.arrowHit(self, null, hit.getLocation(), damage);
   }
}
