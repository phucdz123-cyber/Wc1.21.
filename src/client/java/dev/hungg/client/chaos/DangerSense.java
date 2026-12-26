/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.util.Mth
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.monster.Enemy
 */
package dev.hungg.client.chaos;

import dev.hungg.client.chaos.ChaosCard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Enemy;

public final class DangerSense
extends ChaosCard {
    private static final double RANGE = 12.0;

    DangerSense() {
        super("danger_sense");
    }

    @Override
    protected boolean hasOverlay() {
        return true;
    }

    @Override
    protected void overlay(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        Entity nearest = null;
        double best = 144.0;
        for (Entity e : mc.level.entitiesForRendering()) {
            double d;
            if (!(e instanceof Enemy) || !e.isAlive() || !((d = e.distanceToSqr((Entity)mc.player)) < best)) continue;
            best = d;
            nearest = e;
        }
        if (nearest == null) {
            return;
        }
        float strength = (float)(1.0 - Math.sqrt(best) / 12.0);
        int w = g.guiWidth();
        int h = g.guiHeight();
        int alpha = (int)(strength * 0.5f * 255.0f);
        int red = 0xB00000;
        g.fillGradient(0, 0, w, 36, alpha << 24 | red, red);
        g.fillGradient(0, h - 36, w, h, red, alpha << 24 | red);
        for (int i = 0; i < 14; ++i) {
            int a = (int)((float)alpha * (1.0f - (float)i / 14.0f));
            g.fill(i, 0, i + 1, h, a << 24 | red);
            g.fill(w - 1 - i, 0, w - i, h, a << 24 | red);
        }
        double dx = nearest.getX() - mc.player.getX();
        double dz = nearest.getZ() - mc.player.getZ();
        float targetYaw = (float)Math.toDegrees(Math.atan2(-dx, dz));
        float relative = Mth.wrapDegrees((float)(targetYaw - mc.player.getYRot()));
        int color = -2084816;
        g.pose().pushMatrix();
        g.pose().translate((float)w / 2.0f, (float)h / 2.0f);
        g.pose().rotate((float)Math.toRadians(relative));
        g.fill(-1, -34, 1, -24, color);
        for (int i = 0; i < 6; ++i) {
            g.fill(-i, -42 + i, i + 1, -41 + i, color);
        }
        g.pose().popMatrix();
    }
}

