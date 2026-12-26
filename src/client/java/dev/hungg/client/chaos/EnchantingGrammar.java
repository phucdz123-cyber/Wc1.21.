/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 */
package dev.hungg.client.chaos;

import dev.hungg.client.chaos.ChaosCard;
import net.minecraft.client.Minecraft;

public final class EnchantingGrammar
extends ChaosCard {
    private static final int SCRAMBLED_TICKS = 1800;
    private static final int NORMAL_TICKS = 600;
    private int ticks;
    private boolean normalPhase;

    EnchantingGrammar() {
        super("enchanting_table_grammar");
    }

    @Override
    protected void tick(Minecraft mc) {
        if (++this.ticks < (this.normalPhase ? 600 : 1800)) {
            return;
        }
        this.ticks = 0;
        this.normalPhase = !this.normalPhase;
    }

    @Override
    protected void idle() {
        this.ticks = 0;
        this.normalPhase = false;
    }

    public boolean scrambled() {
        return this.active() && !this.normalPhase;
    }

    public void forceSwitch() {
        this.ticks = 0;
        this.normalPhase = !this.normalPhase;
    }
}

