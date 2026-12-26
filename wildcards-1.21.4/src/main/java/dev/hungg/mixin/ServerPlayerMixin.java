package dev.hungg.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.hungg.effect.EffectHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
   @WrapOperation(
      method = "restoreFrom",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/level/gamerules/GameRules;get(Lnet/minecraft/world/level/gamerules/GameRule;)Ljava/lang/Object;"
      )
   )
   private Object wildcards$keepInventory(GameRules rules, GameRule<?> rule, Operation<Object> original) {
      return rule == GameRules.KEEP_INVENTORY && EffectHooks.keepInventory() ? Boolean.TRUE : original.call(new Object[]{rules, rule});
   }
}
