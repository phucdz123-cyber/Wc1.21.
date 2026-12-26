/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 */
package dev.hungg.client.chaos;

import dev.hungg.client.chaos.ChaosCard;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;

public final class MislabeledHotbar
extends ChaosCard {
    private static final int SCRAMBLED_TICKS = 400;
    private final int[] order = new int[9];
    private boolean scrambled;
    private int ticksLeft;

    MislabeledHotbar() {
        super("mislabeled_hotbar");
    }

    public int shownSlot(int slot) {
        if (!this.scrambled || !this.active() || slot < 0 || slot >= 9) {
            return slot;
        }
        return this.order[slot];
    }

    @Override
    protected void tick(Minecraft mc) {
        if (this.ticksLeft <= 0) {
            this.scrambled = false;
            this.ticksLeft = MislabeledHotbar.normalStretch();
            return;
        }
        if (--this.ticksLeft > 0) {
            return;
        }
        if (this.scrambled) {
            this.scrambled = false;
            this.ticksLeft = MislabeledHotbar.normalStretch();
        } else {
            this.forceScramble();
        }
    }

    @Override
    protected void idle() {
        this.scrambled = false;
        this.ticksLeft = 0;
    }

    private static int normalStretch() {
        return 900 + ThreadLocalRandom.current().nextInt(901);
    }

    public void forceScramble() {
        this.shuffle();
        this.scrambled = true;
        this.ticksLeft = 400;
    }

    private void shuffle() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < 9; ++i) {
            this.order[i] = i;
        }
        for (int attempt = 0; attempt < 20; ++attempt) {
            for (int i = 8; i > 0; --i) {
                int j = random.nextInt(i + 1);
                int tmp = this.order[i];
                this.order[i] = this.order[j];
                this.order[j] = tmp;
            }
            int moved = 0;
            for (int i = 0; i < 9; ++i) {
                if (this.order[i] == i) continue;
                ++moved;
            }
            if (moved < 6) continue;
            return;
        }
    }
}

