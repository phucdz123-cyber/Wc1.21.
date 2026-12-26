/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.util.Util
 */
package dev.hungg.client.chaos;

import dev.hungg.client.chaos.ChaosCard;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

public final class AustraliaMode
extends ChaosCard {
    private static final int NORMAL_TICKS = 1800;
    private static final int FLIPPED_TICKS = 600;
    private static final long TURN_MS = 500L;
    private int ticks;
    private boolean flipped;
    private long changedAt = -500L;

    AustraliaMode() {
        super("australia_mode");
    }

    @Override
    protected void tick(Minecraft mc) {
        if (++this.ticks < (this.flipped ? 600 : 1800)) {
            return;
        }
        this.ticks = 0;
        this.flipped = !this.flipped;
        this.changedAt = Util.getMillis();
    }

    @Override
    protected void idle() {
        this.ticks = 0;
        this.flipped = false;
        this.changedAt = -500L;
    }

    public float roll() {
        if (!this.active()) {
            return 0.0f;
        }
        float progress = Math.min(1.0f, (float)(Util.getMillis() - this.changedAt) / 500.0f);
        progress = progress * progress * (3.0f - 2.0f * progress);
        return (float)Math.PI * (this.flipped ? progress : 1.0f - progress);
    }

    public void forceFlip() {
        this.ticks = 0;
        this.flipped = !this.flipped;
        this.changedAt = Util.getMillis();
    }
}

