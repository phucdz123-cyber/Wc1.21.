/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.core;

import dev.hungg.core.Candidate;
import dev.hungg.core.Rarity;
import java.util.List;

public interface CardPool {
    public List<Candidate> buffs(Rarity var1);

    public List<Candidate> debuffs(Rarity var1);

    public List<String> availableLegendaries();
}

