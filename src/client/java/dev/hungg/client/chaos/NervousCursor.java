/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.platform.InputConstants
 *  com.mojang.blaze3d.platform.Window
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.screens.Screen
 */
package dev.hungg.client.chaos;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import dev.hungg.client.UiChaos;
import dev.hungg.client.chaos.ChaosCard;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public final class NervousCursor
extends ChaosCard {
    private double vx;
    private double vy;
    private int nudges;

    NervousCursor() {
        super("nervous_cursor");
    }

    @Override
    protected void tick(Minecraft mc) {
        Screen screen = mc.gui.screen();
        if (screen == null || UiChaos.exempt(screen) || mc.mouseHandler.isMouseGrabbed()) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        this.vx = Math.max(-1.3, Math.min(1.3, this.vx + (random.nextDouble() - 0.5) * 0.5));
        this.vy = Math.max(-1.3, Math.min(1.3, this.vy + (random.nextDouble() - 0.5) * 0.5));
        ++this.nudges;
        if (!mc.isWindowActive()) {
            return;
        }
        double x = mc.mouseHandler.xpos() + this.vx;
        double y = mc.mouseHandler.ypos() + this.vy;
        if (x < 1.0 || y < 1.0 || x > (double)(mc.getWindow().getScreenWidth() - 1) || y > (double)(mc.getWindow().getScreenHeight() - 1)) {
            return;
        }
        InputConstants.releaseMouse((Window)mc.getWindow(), (double)x, (double)y);
    }

    public int nudges() {
        return this.nudges;
    }
}

