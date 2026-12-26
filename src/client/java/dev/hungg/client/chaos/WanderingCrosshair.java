/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement
 *  net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements
 *  net.minecraft.client.DeltaTracker
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.resources.Identifier
 */
package dev.hungg.client.chaos;

import dev.hungg.client.UiChaos;
import dev.hungg.client.chaos.ChaosCard;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public final class WanderingCrosshair
extends ChaosCard {
    WanderingCrosshair() {
        super("wandering_crosshair");
    }

    @Override
    protected List<Identifier> replaces() {
        return List.of(VanillaHudElements.CROSSHAIR);
    }

    @Override
    protected void render(GuiGraphicsExtractor g, DeltaTracker delta, HudElement original) {
        double t = UiChaos.seconds();
        float ox = (float)(12.0 * Math.sin(t * 0.9) + 8.0 * Math.sin(t * 1.9 + 1.0));
        float oy = (float)(12.0 * Math.cos(t * 1.1) + 8.0 * Math.sin(t * 2.3 + 2.0));
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        original.extractRenderState(g, delta);
        g.pose().popMatrix();
    }
}

