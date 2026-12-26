package dev.hungg.mixin;

import dev.hungg.effect.FrogTongue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.sensing.FrogAttackablesSensor;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FrogAttackablesSensor.class)
public abstract class FrogAttackablesSensorMixin {
   @Inject(method = "isMatchingEntity", at = @At("HEAD"), cancellable = true)
   private void wildcards$rest(ServerLevel level, LivingEntity body, LivingEntity mob, CallbackInfoReturnable<Boolean> cir) {
      if (mob instanceof Player && body instanceof Frog frog && FrogTongue.resting(frog)) {
         cir.setReturnValue(false);
      }
   }
}
