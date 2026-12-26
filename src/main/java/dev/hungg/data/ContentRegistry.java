/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.data;

import dev.hungg.data.DataProblems;
import dev.hungg.data.LegendaryCombo;
import dev.hungg.data.ModifierDefinition;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class ContentRegistry {
    private static final ContentRegistry EMPTY = new ContentRegistry(Map.of(), Map.of());
    private final Map<String, ModifierDefinition> modifiers;
    private final Map<String, LegendaryCombo> combos;

    private ContentRegistry(Map<String, ModifierDefinition> modifiers, Map<String, LegendaryCombo> combos) {
        this.modifiers = Collections.unmodifiableMap(modifiers);
        this.combos = Collections.unmodifiableMap(combos);
    }

    public static ContentRegistry empty() {
        return EMPTY;
    }

    public static ContentRegistry build(Collection<ModifierDefinition> modifiers, Collection<LegendaryCombo> combos, DataProblems problems) {
        Record prev;
        LinkedHashMap<String, ModifierDefinition> mods = new LinkedHashMap<String, ModifierDefinition>();
        LinkedHashMap<String, LegendaryCombo> cmbs = new LinkedHashMap<String, LegendaryCombo>();
        for (ModifierDefinition m : modifiers) {
            prev = mods.putIfAbsent(m.id(), m);
            if (prev == null) continue;
            problems.error(m.source() + ": duplicate id '" + m.id() + "' (already defined in " + ((ModifierDefinition)prev).source() + "); ignored");
        }
        for (LegendaryCombo c : combos) {
            if (mods.containsKey(c.id())) {
                problems.error(c.source() + ": id '" + c.id() + "' is already a modifier, ignored");
                continue;
            }
            prev = cmbs.putIfAbsent(c.id(), c);
            if (prev == null) continue;
            problems.error(c.source() + ": duplicate id '" + c.id() + "' (already defined in " + ((LegendaryCombo)prev).source() + "); ignored");
        }
        return new ContentRegistry(mods, cmbs);
    }

    public Optional<ModifierDefinition> modifier(String id) {
        return Optional.ofNullable(this.modifiers.get(id));
    }

    public Optional<LegendaryCombo> combo(String id) {
        return Optional.ofNullable(this.combos.get(id));
    }

    public Collection<ModifierDefinition> modifiers() {
        return this.modifiers.values();
    }

    public Collection<LegendaryCombo> combos() {
        return this.combos.values();
    }

    public String summary() {
        return this.modifiers.size() + " modifiers, " + this.combos.size() + " legendary combos";
    }
}

