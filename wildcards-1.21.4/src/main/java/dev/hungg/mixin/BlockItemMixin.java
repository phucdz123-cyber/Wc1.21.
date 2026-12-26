package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
   @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
   private void wildcards$noPlacingSand(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
      if (context.getItemInHand().is(ItemTags.SAND) && EffectHooks.sandEdible()) {
         cir.setReturnValue(InteractionResult.PASS);
      }
   }
}
