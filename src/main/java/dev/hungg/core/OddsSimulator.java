/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.core;

import dev.hungg.core.Card;
import dev.hungg.core.CardGenerator;
import dev.hungg.core.CardPool;
import dev.hungg.core.GenerationConfig;
import dev.hungg.core.PityState;
import dev.hungg.core.Rarity;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class OddsSimulator {
    private OddsSimulator() {
    }

    public static Result simulate(GenerationConfig config, CardPool pool, long seed, double progress, int picks) {
        CardGenerator generator = new CardGenerator(config);
        EnumMap<Rarity, Integer> cards = new EnumMap<Rarity, Integer>(Rarity.class);
        EnumMap<Rarity, Integer> atLeast = new EnumMap<Rarity, Integer>(Rarity.class);
        EnumMap<Rarity, Integer> pityForced = new EnumMap<Rarity, Integer>(Rarity.class);
        PityState pity = PityState.ZERO;
        for (int pick = 0; pick < picks; ++pick) {
            for (Rarity due : pity.due(config.pityThresholds())) {
                pityForced.merge(due, 1, Integer::sum);
            }
            List<Card> offered = generator.generate(new CardGenerator.PickContext(seed, pick, progress, Rarity.COMMON, pity), pool);
            Rarity best = Rarity.COMMON;
            for (Card c : offered) {
                cards.merge(c.rarity(), 1, Integer::sum);
                if (c.rarity().compareTo(best) <= 0) continue;
                best = c.rarity();
            }
            for (Rarity r : Rarity.values()) {
                if (!best.atLeast(r)) continue;
                atLeast.merge(r, 1, Integer::sum);
            }
            pity = pity.after(offered.stream().map(Card::rarity).toList());
        }
        return new Result(picks, cards, atLeast, pityForced);
    }

    public record Result(int picks, Map<Rarity, Integer> cards, Map<Rarity, Integer> picksWithAtLeast, Map<Rarity, Integer> pityForced) {
        public double cardShare(Rarity rarity) {
            return (double)this.cards.getOrDefault((Object)rarity, 0).intValue() / (double)(this.picks * 3);
        }

        public double pickShare(Rarity rarity) {
            return (double)this.picksWithAtLeast.getOrDefault((Object)rarity, 0).intValue() / (double)this.picks;
        }
    }
}

