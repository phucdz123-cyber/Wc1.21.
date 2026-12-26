package dev.hungg.mixin;

import dev.hungg.effect.types.CreeperFireworksEffect;
import net.minecraft.world.entity.monster.Creeper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Creeper.class)
public abstract class CreeperMixin {
   @Inject(method = "explodeCreeper", at = @At("HEAD"), cancellable = true)
   private void wildcards$fireworkShow(CallbackInfo ci) {
      if (CreeperFireworksEffect.launch((Creeper)this)) {
         ci.cancel();
      }
   }
}
