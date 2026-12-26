/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.core;

import dev.hungg.core.Rarity;
import dev.hungg.core.SeededRng;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class RarityTable {
    private final List<Anchor> anchors;

    public RarityTable(List<Anchor> anchors) {
        if (anchors.isEmpty()) {
            throw new IllegalArgumentException("at least one anchor required");
        }
        for (int i = 1; i < anchors.size(); ++i) {
            if (!(anchors.get(i).progress() <= anchors.get(i - 1).progress())) continue;
            throw new IllegalArgumentException("anchors must be strictly ascending by progress");
        }
        this.anchors = List.copyOf(anchors);
    }

    public static RarityTable defaults() {
        return new RarityTable(List.of(new Anchor(0.0, new Chances(0.005, 0.06, 0.2, 0.45)), new Anchor(0.25, new Chances(0.015, 0.1015, 0.322, 0.5)), new Anchor(0.5, new Chances(0.025, 0.159, 0.4512, 0.5)), new Anchor(1.0, new Chances(0.05, 0.2316, 0.6575, 0.5))));
    }

    public List<Anchor> anchors() {
        return this.anchors;
    }

    public Chances at(double progress) {
        Anchor first;
        double p = Double.isNaN(progress) ? 0.0 : Math.max(0.0, Math.min(1.0, progress));
        if (p <= (first = this.anchors.get(0)).progress()) {
            return first.chances();
        }
        for (int i = 1; i < this.anchors.size(); ++i) {
            Anchor a = this.anchors.get(i - 1);
            Anchor b = this.anchors.get(i);
            if (!(p <= b.progress())) continue;
            double t = (p - a.progress()) / (b.progress() - a.progress());
            return Chances.lerp(a.chances(), b.chances(), t);
        }
        return this.anchors.get(this.anchors.size() - 1).chances();
    }

    public static Rarity roll(Chances c, SeededRng.Stream rng) {
        if (rng.nextDouble() < c.legendary()) {
            return Rarity.LEGENDARY;
        }
        if (rng.nextDouble() < c.epic()) {
            return Rarity.EPIC;
        }
        if (rng.nextDouble() < c.rare()) {
            return Rarity.RARE;
        }
        if (rng.nextDouble() < c.uncommon()) {
            return Rarity.UNCOMMON;
        }
        return Rarity.COMMON;
    }

    public record Anchor(double progress, Chances chances) {
    }

    public record Chances(double legendary, double epic, double rare, double uncommon) {
        public Chances {
            for (double c : new double[]{legendary, epic, rare, uncommon}) {
                if (c >= 0.0 && c <= 1.0) continue;
                throw new IllegalArgumentException("chance out of [0,1]: " + c);
            }
        }

        public Map<Rarity, Double> effective() {
            EnumMap<Rarity, Double> out = new EnumMap<Rarity, Double>(Rarity.class);
            double left = 1.0;
            out.put(Rarity.LEGENDARY, left * this.legendary);
            out.put(Rarity.EPIC, (left *= 1.0 - this.legendary) * this.epic);
            out.put(Rarity.RARE, (left *= 1.0 - this.epic) * this.rare);
            out.put(Rarity.UNCOMMON, (left *= 1.0 - this.rare) * this.uncommon);
            out.put(Rarity.COMMON, left *= 1.0 - this.uncommon);
            return out;
        }

        static Chances lerp(Chances a, Chances b, double t) {
            return new Chances(a.legendary + (b.legendary - a.legendary) * t, a.epic + (b.epic - a.epic) * t, a.rare + (b.rare - a.rare) * t, a.uncommon + (b.uncommon - a.uncommon) * t);
        }
    }
}

