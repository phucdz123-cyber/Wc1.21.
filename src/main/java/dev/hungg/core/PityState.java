/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.core;

import dev.hungg.core.Rarity;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public record PityState(int uncommon, int rare, int epic, int legendary) {
    public static final PityState ZERO = new PityState(0, 0, 0, 0);

    public int counter(Rarity tier) {
        return switch (tier) {
            default -> throw new MatchException(null, null);
            case Rarity.UNCOMMON -> this.uncommon;
            case Rarity.RARE -> this.rare;
            case Rarity.EPIC -> this.epic;
            case Rarity.LEGENDARY -> this.legendary;
            case Rarity.COMMON -> 0;
        };
    }

    public PityState after(List<Rarity> offered) {
        return new PityState(this.next(Rarity.UNCOMMON, offered), this.next(Rarity.RARE, offered), this.next(Rarity.EPIC, offered), this.next(Rarity.LEGENDARY, offered));
    }

    private int next(Rarity tier, List<Rarity> offered) {
        for (Rarity r : offered) {
            if (!r.atLeast(tier)) continue;
            return 0;
        }
        return this.counter(tier) + 1;
    }

    public List<Rarity> due(Map<Rarity, Integer> thresholds) {
        return Stream.of(Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY).filter(t -> thresholds.getOrDefault(t, 0) > 0 && this.counter((Rarity)((Object)t)) >= (Integer)thresholds.get(t)).toList();
    }
}

