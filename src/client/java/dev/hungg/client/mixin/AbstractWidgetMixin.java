/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.components.AbstractWidget
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Unique
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.ModifyVariable
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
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

@Mixin(value={AbstractWidget.class})
public abstract class AbstractWidgetMixin {
    @Unique
    private boolean wildcards$pushed;

    @Unique
    private float[] wildcards$wiggle() {
        if (!UiChaos.active("jittery_buttons") || UiChaos.exempt()) {
            return null;
        }
        double t = UiChaos.seconds();
        double phase = (double)(System.identityHashCode(this) % 1000) / 1000.0 * Math.PI * 2.0;
        return new float[]{(float)(4.0 * Math.sin(t * 13.0 + phase) + 2.0 * Math.sin(t * 27.0 + phase * 2.0)), (float)(4.0 * Math.cos(t * 11.0 + phase * 1.7) + 2.0 * Math.cos(t * 23.0 + phase * 3.0))};
    }

    @Inject(method={"extractRenderState"}, at={@At(value="HEAD")})
    private void wildcards$push(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        float[] o = this.wildcards$wiggle();
        boolean bl = this.wildcards$pushed = o != null;
        if (o != null) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(o[0], o[1]);
        }
    }

    @Inject(method={"extractRenderState"}, at={@At(value="RETURN")})
    private void wildcards$pop(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        if (this.wildcards$pushed) {
            graphics.pose().popMatrix();
            this.wildcards$pushed = false;
        }
    }

    @ModifyVariable(method={"areCoordinatesInRectangle"}, at={@At(value="HEAD")}, argsOnly=true, ordinal=0)
    private double wildcards$hitX(double x) {
        float[] o = this.wildcards$wiggle();
        return o == null ? x : x - (double)o[0];
    }

    @ModifyVariable(method={"areCoordinatesInRectangle"}, at={@At(value="HEAD")}, argsOnly=true, ordinal=1)
    private double wildcards$hitY(double y) {
        float[] o = this.wildcards$wiggle();
        return o == null ? y : y - (double)o[1];
    }
}

