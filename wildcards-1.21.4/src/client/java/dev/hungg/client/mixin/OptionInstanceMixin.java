package dev.hungg.client.mixin;

import dev.hungg.client.AutoJumpLock;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(OptionInstance.class)
public abstract class OptionInstanceMixin {
   @Inject(method = "set", at = @At("HEAD"), cancellable = true)
   private void wildcards$autoJumpStaysOn(Object value, CallbackInfo ci) {
      if (Boolean.FALSE.equals(value) && AutoJumpLock.holds(this)) {
         ci.cancel();
      }
   }

   @Inject(
      method = "createButton(Lnet/minecraft/client/Options;IIILnet/minecraft/client/OptionInstance$ValueUpdateListener;)Lnet/minecraft/client/gui/components/AbstractWidget;",
      at = @At("RETURN")
   )
   private void wildcards$greyOutAutoJump(CallbackInfoReturnable<AbstractWidget> cir) {
      if (AutoJumpLock.holds(this)) {
         ((AbstractWidget)cir.getReturnValue()).active = false;
      }
   }
}
