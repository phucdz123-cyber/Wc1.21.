package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import dev.hungg.client.chaos.NoF3;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DebugScreenEntryList.class)
public abstract class DebugScreenEntryListMixin {
   @Inject(method = "setOverlayVisible", at = @At("HEAD"), cancellable = true)
   private void wildcards$noOverlay(boolean visible, CallbackInfo ci) {
      if (visible && ClientRun.has("wildcards:no_f3")) {
         NoF3.denied();
         ci.cancel();
      }
   }
}
