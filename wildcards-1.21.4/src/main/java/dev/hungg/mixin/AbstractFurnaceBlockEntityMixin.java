package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class AbstractFurnaceBlockEntityMixin {
   @Inject(
      method = "getTotalCookTime(Lnet/minecraft/world/item/crafting/RecipeHolder;Lnet/minecraft/world/level/block/entity/AbstractFurnaceBlockEntity;)I",
      at = @At("RETURN"),
      cancellable = true
   )
   private static void wildcards$slowCooker(CallbackInfoReturnable<Integer> cir) {
      cir.setReturnValue(EffectHooks.furnaceCookTime(cir.getReturnValueI()));
   }
}
