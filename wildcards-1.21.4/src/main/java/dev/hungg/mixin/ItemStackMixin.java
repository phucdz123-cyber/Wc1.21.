package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
   @ModifyVariable(
      method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
      at = @At("HEAD"),
      argsOnly = true
   )
   private int wildcards$modifyDurability(int amount) {
      return EffectHooks.modifyDurability(amount);
   }
}
