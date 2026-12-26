package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import dev.hungg.client.chaos.NoF3;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(KeyboardHandler.class)
public abstract class KeyboardHandlerMixin {
   @Inject(method = "handleDebugKeys", at = @At("HEAD"), cancellable = true)
   private void wildcards$noDebugKeys(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
      if (ClientRun.has("wildcards:no_f3")) {
         NoF3.denied();
         cir.setReturnValue(false);
      }
   }
}
