/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.core;

import dev.hungg.core.Candidate;
import dev.hungg.core.Card;
import dev.hungg.core.CardPool;
import dev.hungg.core.GenerationConfig;
import dev.hungg.core.PityState;
import dev.hungg.core.Rarity;
import dev.hungg.core.RarityTable;
import dev.hungg.core.SeededRng;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class CardGenerator {
    public static final int CARDS_PER_PICK = 3;
    private final GenerationConfig config;

    public CardGenerator(GenerationConfig config) {
        this.config = config;
    }

    public List<Card> generate(PickContext ctx, CardPool pool) {
        List<String> legendaries = CardGenerator.sorted(pool.availableLegendaries());
        RarityTable.Chances chances = this.config.table().at(ctx.progress());
        Rarity[] rarities = new Rarity[3];
        for (int slot = 0; slot < 3; ++slot) {
            rarities[slot] = RarityTable.roll(chances, SeededRng.stream(ctx.seed(), ctx.pickIndex(), slot, 0, SeededRng.Purpose.RARITY));
        }
        boolean[] upgradable = new boolean[3];
        Arrays.fill(upgradable, true);
        if (ctx.opening()) {
            Arrays.fill((Object[])rarities, (Object)Rarity.LEGENDARY);
            rarities[SeededRng.stream((long)ctx.seed(), (int)ctx.pickIndex(), (int)4, (int)0, (SeededRng.Purpose)SeededRng.Purpose.RARITY).nextInt((int)3)] = Rarity.EPIC;
        }
        this.enforce(ctx, rarities, upgradable, !legendaries.isEmpty());
        CardGenerator.capLegendaries(rarities, legendaries.size());
        ArrayList<Card> cards = new ArrayList<Card>();
        HashSet<String> used = new HashSet<String>();
        for (int slot = 0; slot < 3; ++slot) {
            Card card = this.assemble(ctx, slot, 0, rarities[slot], used, legendaries, pool);
            CardGenerator.remember(card, used);
            cards.add(card);
        }
        return cards;
    }

    public Card reroll(PickContext ctx, List<Card> current, int slot, int rerollIndex, CardPool pool) {
        HashSet<String> used = new HashSet<String>();
        for (Card c : current) {
            CardGenerator.remember(c, used);
        }
        List<String> legendaries = CardGenerator.sorted(pool.availableLegendaries()).stream().filter(id -> !used.contains(id)).toList();
        Rarity[] rarities = new Rarity[current.size()];
        boolean[] upgradable = new boolean[current.size()];
        for (int i = 0; i < rarities.length; ++i) {
            rarities[i] = current.get(i).rarity();
        }
        rarities[slot] = RarityTable.roll(this.config.table().at(ctx.progress()), SeededRng.stream(ctx.seed(), ctx.pickIndex(), slot, rerollIndex, SeededRng.Purpose.RARITY));
        upgradable[slot] = true;
        this.enforce(ctx, rarities, upgradable, !legendaries.isEmpty());
        if (rarities[slot] == Rarity.LEGENDARY && legendaries.isEmpty()) {
            rarities[slot] = Rarity.EPIC;
        }
        return this.assemble(ctx, slot, rerollIndex, rarities[slot], used, legendaries, pool);
    }

    List<Rarity> requirements(PickContext ctx, boolean legendaryAvailable) {
        LinkedHashSet<Rarity> reqs = new LinkedHashSet<Rarity>();
        reqs.add(ctx.minimumRarity());
        reqs.addAll(ctx.pity().due(this.config.pityThresholds()));
        ArrayList<Rarity> out = new ArrayList<Rarity>();
        for (Rarity r : reqs) {
            if (r == Rarity.COMMON) continue;
            out.add(r == Rarity.LEGENDARY && !legendaryAvailable ? Rarity.EPIC : r);
        }
        out.sort(Comparator.reverseOrder());
        return out;
    }

    private void enforce(PickContext ctx, Rarity[] rarities, boolean[] upgradable, boolean legendaryAvailable) {
        block0: for (int k = 0; k < ctx.floors().size(); ++k) {
            Rarity floor = ctx.floors().get(k);
            if (floor == Rarity.LEGENDARY && !legendaryAvailable) {
                floor = Rarity.EPIC;
            }
            while (CardGenerator.countAtLeast(rarities, floor) < k + 1) {
                int lowest = -1;
                for (int i = 0; i < rarities.length; ++i) {
                    if (!upgradable[i] || rarities[i].compareTo(floor) >= 0 || lowest >= 0 && rarities[i].compareTo(rarities[lowest]) >= 0) continue;
                    lowest = i;
                }
                if (lowest < 0) continue block0;
                rarities[lowest] = floor;
            }
        }
        for (Rarity req : this.requirements(ctx, legendaryAvailable)) {
            boolean satisfied = false;
            for (Rarity r : rarities) {
                satisfied |= r.atLeast(req);
            }
            if (satisfied) continue;
            int lowest = -1;
            for (int i = 0; i < rarities.length; ++i) {
                if (!upgradable[i] || lowest >= 0 && rarities[i].compareTo(rarities[lowest]) >= 0) continue;
                lowest = i;
            }
            if (lowest < 0) continue;
            rarities[lowest] = req;
        }
    }

    private static int countAtLeast(Rarity[] rarities, Rarity floor) {
        int n = 0;
        for (Rarity r : rarities) {
            if (!r.atLeast(floor)) continue;
            ++n;
        }
        return n;
    }

    private static void capLegendaries(Rarity[] rarities, int available) {
        int seen = 0;
        for (int i = 0; i < rarities.length; ++i) {
            if (rarities[i] != Rarity.LEGENDARY || ++seen <= available) continue;
            rarities[i] = Rarity.EPIC;
        }
    }

    private Card assemble(PickContext ctx, int slot, int rerollIndex, Rarity rarity, Set<String> used, List<String> legendaries, CardPool pool) {
        if (rarity == Rarity.LEGENDARY) {
            List<String> free = legendaries.stream().filter(id -> !used.contains(id)).toList();
            if (!free.isEmpty()) {
                SeededRng.Stream rng = SeededRng.stream(ctx.seed(), ctx.pickIndex(), slot, rerollIndex, SeededRng.Purpose.LEGENDARY);
                return Card.legendary(free.get(rng.nextInt(free.size())));
            }
            rarity = Rarity.EPIC;
        }
        Candidate buff = this.draw(ctx, slot, rerollIndex, SeededRng.Purpose.BUFF, rarity, used, pool, true);
        HashSet<String> withBuff = new HashSet<String>(used);
        withBuff.add(buff.id());
        Candidate debuff = this.draw(ctx, slot, rerollIndex, SeededRng.Purpose.DEBUFF, rarity, withBuff, pool, false);
        boolean hidden = false;
        double chance = Math.min(1.0, debuff.hideChance() * this.config.hideChanceMultiplier());
        if (chance > 0.0) {
            hidden = SeededRng.stream(ctx.seed(), ctx.pickIndex(), slot, rerollIndex, SeededRng.Purpose.HIDDEN).nextDouble() < chance;
        }
        return Card.standard(rarity, buff.id(), debuff.id(), hidden);
    }

    private Candidate draw(PickContext ctx, int slot, int rerollIndex, SeededRng.Purpose purpose, Rarity rarity, Set<String> used, CardPool pool, boolean buff) {
        ArrayList<Rarity> order = new ArrayList<Rarity>();
        Rarity r = rarity;
        while (true) {
            order.add(r);
            if (r == Rarity.COMMON) break;
            r = r.lower();
        }
        for (int i = rarity.ordinal() + 1; i < Rarity.values().length; ++i) {
            order.add(Rarity.values()[i]);
        }
        for (Rarity r2 : order) {
            List<Candidate> options;
            if (r2 == Rarity.LEGENDARY || (options = (buff ? pool.buffs(r2) : pool.debuffs(r2)).stream().filter(c -> !used.contains(c.id())).sorted(Comparator.comparing(Candidate::id)).toList()).isEmpty()) continue;
            return CardGenerator.weighted(options, SeededRng.stream(ctx.seed(), ctx.pickIndex(), slot, rerollIndex, purpose));
        }
        throw new IllegalStateException("No " + (buff ? "buff" : "debuff") + " candidates available for any rarity");
    }

    private static Candidate weighted(List<Candidate> sortedOptions, SeededRng.Stream rng) {
        long total = 0L;
        for (Candidate c : sortedOptions) {
            total += (long)Math.max(0, c.weight());
        }
        if (total <= 0L) {
            return sortedOptions.get(rng.nextInt(sortedOptions.size()));
        }
        double roll = rng.nextDouble() * (double)total;
        for (Candidate c : sortedOptions) {
            if (!((roll -= (double)Math.max(0, c.weight())) < 0.0)) continue;
            return c;
        }
        return sortedOptions.get(sortedOptions.size() - 1);
    }

    private static void remember(Card card, Set<String> used) {
        if (card.comboId() != null) {
            used.add(card.comboId());
        }
        if (card.buffId() != null) {
            used.add(card.buffId());
        }
        if (card.debuffId() != null) {
            used.add(card.debuffId());
        }
    }

    private static List<String> sorted(List<String> ids) {
        return ids.stream().sorted().toList();
    }

    public record PickContext(long seed, int pickIndex, double progress, Rarity minimumRarity, PityState pity, boolean opening, List<Rarity> floors) {
        public PickContext {
            floors = floors == null ? List.of() : floors.stream().sorted(Comparator.reverseOrder()).toList();
        }

        public PickContext(long seed, int pickIndex, double progress, Rarity minimumRarity, PityState pity, boolean opening) {
            this(seed, pickIndex, progress, minimumRarity, pity, opening, List.of());
        }

        public PickContext(long seed, int pickIndex, double progress, Rarity minimumRarity, PityState pity) {
            this(seed, pickIndex, progress, minimumRarity, pity, false, List.of());
        }
    }
}

