/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 */
package dev.hungg.network;

import com.google.gson.JsonObject;
import dev.hungg.core.Card;
import dev.hungg.core.Rarity;
import dev.hungg.data.ContentRegistry;
import dev.hungg.data.EffectSpec;
import dev.hungg.data.LegendaryCombo;
import dev.hungg.data.ModifierDefinition;
import dev.hungg.data.Polarity;
import dev.hungg.effect.EffectResolver;
import dev.hungg.effect.EffectTypes;
import dev.hungg.effect.Resolved;
import dev.hungg.network.ActiveEntry;
import dev.hungg.network.CardView;
import dev.hungg.state.RunState;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

public final class Views {
    private Views() {
    }

    private static List<String> categories(ModifierDefinition def) {
        return def.categories().stream().map(Enum::name).map(s -> s.toLowerCase(Locale.ROOT)).sorted().toList();
    }

    private static EffectSpec effectFor(ModifierDefinition def, Rarity rarity) {
        return def.tiers().stream().filter(t -> t.rarity() == rarity).findFirst().orElse(def.tiers().get(0)).effect();
    }

    public static CardView card(Card card, ContentRegistry content) {
        if (card.isCombo()) {
            LegendaryCombo combo = content.combo(card.comboId()).orElse(null);
            return new CardView(Rarity.LEGENDARY, card.comboId(), "", "", false, combo == null ? List.of() : EffectTypes.describe(combo.buff()), combo == null ? List.of() : EffectTypes.describe(combo.debuff()), List.of(), List.of());
        }
        ModifierDefinition buff = content.modifier(card.buffId()).orElse(null);
        ModifierDefinition debuff = content.modifier(card.debuffId()).orElse(null);
        boolean hide = card.hidden();
        return new CardView(card.rarity(), "", card.buffId(), hide ? "" : card.debuffId(), hide, buff == null ? List.of() : EffectTypes.describe(Views.effectFor(buff, card.rarity())), hide || debuff == null ? List.of() : EffectTypes.describe(Views.effectFor(debuff, card.rarity())), buff == null ? List.of() : Views.categories(buff), hide || debuff == null ? List.of() : Views.categories(debuff));
    }

    public static List<ActiveEntry> active(RunState run, ContentRegistry content, UUID viewer) {
        Map<String, Resolved> resolved = EffectResolver.resolve(run, content, message -> {});
        ArrayList<ActiveEntry> out = new ArrayList<ActiveEntry>();
        for (Resolved r : resolved.values()) {
            JsonLast last = new JsonLast(r);
            String key = r.key();
            if (key.endsWith("/buff") || key.endsWith("/debuff")) {
                boolean buff = key.endsWith("/buff");
                String comboId = key.substring(0, key.length() - (buff ? "/buff" : "/debuff").length());
                out.add(new ActiveEntry(buff ? 1 : 2, comboId, !buff, Rarity.LEGENDARY, r.stacks(), last.args(), List.of(), false, 0L));
                continue;
            }
            ModifierDefinition def = content.modifier(key).orElse(null);
            if (def == null) continue;
            boolean scaling = def.hasTag("scaling");
            out.add(new ActiveEntry(0, key, def.polarity() == Polarity.DEBUFF, Views.rarityOf(run, key, def), r.stacks(), last.args(), Views.categories(def), scaling, scaling ? Views.counter(run, key, viewer) : 0L));
        }
        out.sort(Comparator.comparing(ActiveEntry::debuff).thenComparing(e -> -e.rarity().ordinal()).thenComparing(ActiveEntry::id));
        return out;
    }

    private static Rarity rarityOf(RunState run, String id, ModifierDefinition def) {
        for (RunState.AppliedCard c : run.applied()) {
            if (!id.equals(c.buffId()) && !id.equals(c.debuffId())) continue;
            return c.rarity();
        }
        return def.tiers().get(0).rarity();
    }

    private static long counter(RunState run, String id, UUID viewer) {
        long total = 0L;
        for (Map.Entry<String, Long> e : run.scalingCounters().entrySet()) {
            if (!e.getKey().startsWith(id + "/") || !e.getKey().endsWith("/" + String.valueOf(viewer))) continue;
            total += e.getValue().longValue();
        }
        return total;
    }

    private record JsonLast(Resolved resolved) {
        List<String> args() {
            List<JsonObject> apps = this.resolved.applications();
            return apps.isEmpty() ? List.of() : EffectTypes.describe(new EffectSpec(this.resolved.type(), apps.get(apps.size() - 1)));
        }
    }
}

