/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.core;

public enum Rarity {
    COMMON,
    UNCOMMON,
    RARE,
    EPIC,
    LEGENDARY;


    public boolean atLeast(Rarity other) {
        return this.compareTo(other) >= 0;
    }

    public Rarity lower() {
        return Rarity.values()[Math.max(0, this.ordinal() - 1)];
    }
}

