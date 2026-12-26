package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
   private static final float HEAD_SCALE = 3.0F;

   @Inject(method = "setupAnim", at = @At("TAIL"))
   private void wildcards$bigHead(HumanoidRenderState state, CallbackInfo ci) {
      if (state instanceof AvatarRenderState) {
         HumanoidModel<?> self = (HumanoidModel<?>)this;
         float scale = ClientRun.has("wildcards:big_head") ? 3.0F : 1.0F;
         self.head.xScale = scale;
         self.head.yScale = scale;
         self.head.zScale = scale;
      }
   }
}
