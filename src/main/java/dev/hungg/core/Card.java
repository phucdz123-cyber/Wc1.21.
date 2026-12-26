/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.core;

import dev.hungg.core.Rarity;

public record Card(Rarity rarity, String comboId, String buffId, String debuffId, boolean hidden) {
    public static Card legendary(String comboId) {
        return new Card(Rarity.LEGENDARY, comboId, null, null, false);
    }

    public static Card standard(Rarity rarity, String buffId, String debuffId, boolean hidden) {
        return new Card(rarity, null, buffId, debuffId, hidden);
    }

    public boolean isCombo() {
        return this.comboId != null;
    }
}

