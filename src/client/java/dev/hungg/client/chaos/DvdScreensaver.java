/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement
 *  net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements
 *  net.minecraft.client.DeltaTracker
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.resources.sounds.SimpleSoundInstance
 *  net.minecraft.client.resources.sounds.SoundInstance
 *  net.minecraft.resources.Identifier
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.util.Util
 */
package dev.hungg.client.chaos;

import dev.hungg.client.chaos.ChaosCard;
import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Util;

public final class DvdScreensaver
extends ChaosCard {
    private boolean started;
    private double x;
    private double y;
    private double vx = 52.0;
    private double vy = -41.0;
    private long last;

    DvdScreensaver() {
        super("dvd_screensaver");
    }

    @Override
    protected List<Identifier> replaces() {
        return List.of(VanillaHudElements.HOTBAR);
    }

    @Override
    protected void idle() {
        this.started = false;
    }

    @Override
    protected void render(GuiGraphicsExtractor g, DeltaTracker delta, HudElement original) {
        float[] o = this.offset(g.guiWidth(), g.guiHeight());
        g.pose().pushMatrix();
        g.pose().translate(o[0], o[1]);
        original.extractRenderState(g, delta);
        g.pose().popMatrix();
    }

    private float[] offset(int width, int height) {
        long now = Util.getMillis();
        double dt = this.started ? Math.min(0.1, (double)(now - this.last) / 1000.0) : 0.0;
        this.last = now;
        double homeX = (double)width / 2.0 - 91.0;
        double homeY = height - 22;
        if (!this.started) {
            this.started = true;
            this.x = homeX;
            this.y = homeY;
        }
        this.x += this.vx * dt;
        this.y += this.vy * dt;
        boolean hitX = false;
        boolean hitY = false;
        double maxX = width - 182;
        double maxY = height - 22;
        if (this.x < 0.0) {
            this.x = 0.0;
            this.vx = Math.abs(this.vx);
            hitX = true;
        } else if (this.x > maxX) {
            this.x = maxX;
            this.vx = -Math.abs(this.vx);
            hitX = true;
        }
        if (this.y < 0.0) {
            this.y = 0.0;
            this.vy = Math.abs(this.vy);
            hitY = true;
        } else if (this.y > maxY) {
            this.y = maxY;
            this.vy = -Math.abs(this.vy);
            hitY = true;
        }
        if (hitX && hitY) {
            Minecraft.getInstance().getSoundManager().play((SoundInstance)SimpleSoundInstance.forUI((SoundEvent)SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, (float)1.0f, (float)1.0f));
        }
        return new float[]{(float)(this.x - homeX), (float)(this.y - homeY)};
    }
}

