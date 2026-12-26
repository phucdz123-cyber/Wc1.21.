package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
   @Shadow
   @Final
   private GameRenderState gameRenderState;

   @ModifyVariable(method = "bobView", at = @At("STORE"), ordinal = 1)
   private float wildcards$shakier(float bob) {
      return bob * ClientRun.shakeScale();
   }

   @Inject(method = "extractOptions", at = @At("TAIL"))
   private void wildcards$shakeEvenIfOff(CallbackInfo ci) {
      if (ClientRun.has("wildcards:camera_shake")) {
         this.gameRenderState.optionsRenderState.bobView = true;
      }
   }

   @Inject(method = "bobView", at = @At("HEAD"), cancellable = true)
   private void wildcards$noBob(CallbackInfo ci) {
      if (ClientRun.has("wildcards:garou")) {
         ci.cancel();
      }
   }
}
