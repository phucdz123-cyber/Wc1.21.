/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 */
package dev.hungg.effect;

import com.google.gson.JsonObject;
import dev.hungg.data.ContentRegistry;
import dev.hungg.data.EffectSpec;
import dev.hungg.data.LegendaryCombo;
import dev.hungg.data.ModifierDefinition;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Resolved;
import dev.hungg.state.RunState;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public final class EffectResolver {
    public static final String BUFF_SUFFIX = "/buff";
    public static final String DEBUFF_SUFFIX = "/debuff";

    private EffectResolver() {
    }

    public static Map<String, Resolved> resolve(RunState run, ContentRegistry content, Consumer<String> warn) {
        LinkedHashMap<String, MutableResolved> out = new LinkedHashMap<String, MutableResolved>();
        for (RunState.AppliedCard card : run.applied()) {
            if (card.comboId() != null) {
                LegendaryCombo combo = content.combo(card.comboId()).orElse(null);
                if (combo == null) {
                    warn.accept("Active legendary combo '" + card.comboId() + "' no longer exists; ignored");
                } else {
                    EffectResolver.add(out, combo.id() + BUFF_SUFFIX, combo.buff(), Stacking.UNIQUE);
                    EffectResolver.add(out, combo.id() + DEBUFF_SUFFIX, combo.debuff(), Stacking.UNIQUE);
                }
            }
            EffectResolver.addModifier(out, content, card, card.buffId(), warn);
            EffectResolver.addModifier(out, content, card, card.debuffId(), warn);
        }
        LinkedHashMap<String, Resolved> result = new LinkedHashMap<String, Resolved>();
        out.forEach((key, m) -> result.put((String)key, new Resolved((String)key, m.type, m.stacking, m.applications)));
        return result;
    }

    private static void addModifier(Map<String, MutableResolved> out, ContentRegistry content, RunState.AppliedCard card, String id, Consumer<String> warn) {
        if (id == null) {
            return;
        }
        ModifierDefinition def = content.modifier(id).orElse(null);
        if (def == null) {
            warn.accept("Active modifier '" + id + "' no longer exists; ignored");
            return;
        }
        ModifierDefinition.Tier tier = def.tiers().stream().filter(t -> t.rarity() == card.rarity()).findFirst().orElse(def.tiers().get(0));
        EffectResolver.add(out, def.id(), tier.effect(), def.stacking());
    }

    private static void add(Map<String, MutableResolved> out, String key, EffectSpec spec, Stacking stacking) {
        MutableResolved m = out.get(key);
        if (m == null) {
            m = new MutableResolved(spec.type(), stacking);
            out.put(key, m);
        } else if (stacking == Stacking.UNIQUE) {
            return;
        }
        m.type = spec.type();
        m.applications.add(spec.params());
    }

    private static final class MutableResolved {
        String type;
        final Stacking stacking;
        final List<JsonObject> applications = new ArrayList<JsonObject>();

        MutableResolved(String type, Stacking stacking) {
            this.type = type;
            this.stacking = stacking;
        }
    }
}

