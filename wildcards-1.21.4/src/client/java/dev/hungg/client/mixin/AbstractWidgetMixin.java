package dev.hungg.client.mixin;

import dev.hungg.client.UiChaos;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractWidget.class)
public abstract class AbstractWidgetMixin {
   @Unique
   private boolean wildcards$pushed;

   @Unique
   private float[] wildcards$wiggle() {
      if (UiChaos.active("jittery_buttons") && !UiChaos.exempt()) {
         double t = UiChaos.seconds();
         double phase = System.identityHashCode(this) % 1000 / 1000.0 * Math.PI * 2.0;
         return new float[]{
            (float)(4.0 * Math.sin(t * 13.0 + phase) + 2.0 * Math.sin(t * 27.0 + phase * 2.0)),
            (float)(4.0 * Math.cos(t * 11.0 + phase * 1.7) + 2.0 * Math.cos(t * 23.0 + phase * 3.0))
         };
      } else {
         return null;
      }
   }

   @Inject(method = "extractRenderState", at = @At("HEAD"))
   private void wildcards$push(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
      float[] o = this.wildcards$wiggle();
      this.wildcards$pushed = o != null;
      if (o != null) {
         graphics.pose().pushMatrix();
         graphics.pose().translate(o[0], o[1]);
      }
   }

   @Inject(method = "extractRenderState", at = @At("RETURN"))
   private void wildcards$pop(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
      if (this.wildcards$pushed) {
         graphics.pose().popMatrix();
         this.wildcards$pushed = false;
      }
   }

   @ModifyVariable(method = "areCoordinatesInRectangle", at = @At("HEAD"), argsOnly = true, ordinal = 0)
   private double wildcards$hitX(double x) {
      float[] o = this.wildcards$wiggle();
      return o == null ? x : x - o[0];
   }

   @ModifyVariable(method = "areCoordinatesInRectangle", at = @At("HEAD"), argsOnly = true, ordinal = 1)
   private double wildcards$hitY(double y) {
      float[] o = this.wildcards$wiggle();
      return o == null ? y : y - o[1];
   }
}
