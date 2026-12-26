package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.UseEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
   private boolean wildcards$shieldUp() {
      LocalPlayer self = (LocalPlayer)this;
      return ClientRun.has("wildcards:flexible_defense") && self.getUseItem().has(DataComponents.BLOCKS_ATTACKS);
   }

   private boolean wildcards$spearCharging() {
      LocalPlayer self = (LocalPlayer)this;
      return ClientRun.has("wildcards:longinus") && self.isUsingItem() && self.getUseItem().has(DataComponents.KINETIC_WEAPON);
   }

   @Inject(method = "itemUseSpeedMultiplier", at = @At("RETURN"), cancellable = true)
   private void wildcards$useSlowdown(CallbackInfoReturnable<Float> cir) {
      if (this.wildcards$shieldUp()) {
         cir.setReturnValue(1.0F);
      } else if (this.wildcards$spearCharging()) {
         cir.setReturnValue(UseEffects.DEFAULT.speedMultiplier());
      }
   }

   @Inject(method = "isSlowDueToUsingItem", at = @At("RETURN"), cancellable = true)
   private void wildcards$sprintRule(CallbackInfoReturnable<Boolean> cir) {
      if (this.wildcards$shieldUp()) {
         cir.setReturnValue(false);
      } else if (this.wildcards$spearCharging()) {
         cir.setReturnValue(true);
      }
   }
}
