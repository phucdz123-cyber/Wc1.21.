/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement
 *  net.minecraft.client.DeltaTracker
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.resources.Identifier
 */
package dev.hungg.client.chaos;

import dev.hungg.client.UiChaos;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

public abstract class ChaosCard {
    private final String id;

    protected ChaosCard(String id) {
        this.id = id;
    }

    public final String id() {
        return this.id;
    }

    public final boolean active() {
        return UiChaos.active(this.id);
    }

    protected void tick(Minecraft mc) {
    }

    protected void idle() {
    }

    protected List<Identifier> replaces() {
        return List.of();
    }

    protected void render(GuiGraphicsExtractor g, DeltaTracker delta, HudElement original) {
        original.extractRenderState(g, delta);
    }

    protected void render(Identifier part, GuiGraphicsExtractor g, DeltaTracker delta, HudElement original) {
        this.render(g, delta, original);
    }

    protected boolean hasOverlay() {
        return false;
    }

    protected void overlay(GuiGraphicsExtractor g) {
    }
}

