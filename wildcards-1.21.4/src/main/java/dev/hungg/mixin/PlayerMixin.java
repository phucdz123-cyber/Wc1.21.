package dev.hungg.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.hungg.effect.EffectHooks;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
public abstract class PlayerMixin {
   @WrapOperation(
      method = {"dropEquipment", "getBaseExperienceReward"},
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"
      )
   )
   private Object wildcards$keepInventory(GameRules rules, GameRule<?> rule, Operation<Object> original) {
      return rule == GameRules.KEEP_INVENTORY && EffectHooks.keepInventory() ? Boolean.TRUE : original.call(new Object[]{rules, rule});
   }

   @Inject(method = "canGlide", at = @At("HEAD"), cancellable = true)
   private void wildcards$glideWithoutWings(CallbackInfoReturnable<Boolean> cir) {
      Player self = (Player)this;
      if (EffectHooks.gliderActive() && !self.getAbilities().flying && !self.onGround() && !self.isPassenger() && !self.hasEffect(MobEffects.LEVITATION)) {
         cir.setReturnValue(true);
      }
   }
}
