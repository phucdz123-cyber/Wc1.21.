/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonArray
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 */
package dev.hungg.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.hungg.core.Rarity;
import dev.hungg.data.Category;
import dev.hungg.data.DataException;
import dev.hungg.data.DataProblems;
import dev.hungg.data.EffectSpec;
import dev.hungg.data.JsonFields;
import dev.hungg.data.LangKeys;
import dev.hungg.data.LegendaryCombo;
import dev.hungg.data.ModifierDefinition;
import dev.hungg.data.Polarity;
import dev.hungg.data.Stacking;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

public final class ContentParser {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");
    public static final int DEFAULT_WEIGHT = 10;
    public static final double DEFAULT_HIDE_CHANCE = 0.25;
    private final Set<String> knownEffects;
    private final DataProblems problems;

    public ContentParser(Set<String> knownEffects, DataProblems problems) {
        this.knownEffects = knownEffects;
        this.problems = problems;
    }

    private <T> List<T> parseAll(JsonElement root, String source, EntryParser<T> parser) {
        ArrayList<T> out = new ArrayList<T>();
        ArrayList<JsonElement> entries = new ArrayList<JsonElement>();
        boolean grouped = false;
        if (root != null && root.isJsonArray()) {
            grouped = true;
            root.getAsJsonArray().forEach(entries::add);
        } else if (root != null && root.isJsonObject() && root.getAsJsonObject().has("entries")) {
            grouped = true;
            JsonElement list = root.getAsJsonObject().get("entries");
            if (!list.isJsonArray()) {
                this.problems.error(source + ": entries: expected a list");
                return out;
            }
            list.getAsJsonArray().forEach(entries::add);
        } else {
            entries.add(root);
        }
        for (int i = 0; i < entries.size(); ++i) {
            String where = grouped ? source + "[" + i + "]" : source;
            try {
                out.add(parser.parse((JsonElement)entries.get(i), where));
                continue;
            }
            catch (DataException e) {
                this.problems.error(e.getMessage());
                continue;
            }
            catch (RuntimeException e) {
                this.problems.error(where + ": unexpected problem: " + String.valueOf(e));
            }
        }
        return out;
    }

    public List<ModifierDefinition> modifiers(JsonElement root, String source, String defaultNamespace) {
        return this.parseAll(root, source, (e, where) -> this.modifier(e, where, defaultNamespace));
    }

    public List<LegendaryCombo> combos(JsonElement root, String source, String defaultNamespace) {
        return this.parseAll(root, source, (e, where) -> this.combo(e, where, defaultNamespace));
    }

    private static String id(JsonFields f, String defaultNamespace) {
        Object id = f.string("id");
        if (((String)id).indexOf(58) < 0) {
            id = defaultNamespace + ":" + (String)id;
        }
        if (!ID.matcher((CharSequence)id).matches()) {
            throw new DataException(f.path() + ": id: '" + (String)id + "' is not a valid id (use lowercase letters, digits and _ . - in 'namespace:name')");
        }
        f.label((String)id);
        return id;
    }

    private EffectSpec effect(JsonFields f, String key) {
        JsonObject obj = f.object(key);
        JsonElement type = obj.get("type");
        if (type == null || !type.isJsonPrimitive() || !type.getAsJsonPrimitive().isString()) {
            throw new DataException(f.path() + ": " + key + ".type: required field is missing (a registered effect type)");
        }
        String name = type.getAsString();
        if (!this.knownEffects.contains(name)) {
            throw new DataException(f.path() + ": " + key + ".type: unknown effect type '" + name + "' (known: " + String.join((CharSequence)", ", new TreeSet<String>(this.knownEffects)) + ")");
        }
        JsonObject params = obj.deepCopy();
        params.remove("type");
        return new EffectSpec(name, params);
    }

    private ModifierDefinition modifier(JsonElement element, String where, String ns) {
        JsonFields f = JsonFields.of(element, where);
        String id = ContentParser.id(f, ns);
        Polarity polarity = f.enumValue("polarity", Polarity.class);
        Set<Category> categories = f.enums("categories", Category.class);
        if (categories.isEmpty()) {
            throw new DataException(f.path() + ": categories: at least one is required (" + JsonFields.names(Category.class) + ")");
        }
        int weight = f.integer("weight", 10, 1, 100000);
        Stacking stacking = f.enumValue("stacking", Stacking.class, Stacking.ADDITIVE);
        boolean enabled = f.bool("enabled", true);
        LinkedHashSet<String> tags = new LinkedHashSet<String>(f.strings("tags"));
        boolean hideable = f.bool("hideable", false);
        double hideChance = f.number("hide_chance", hideable ? 0.25 : 0.0, 0.0, 1.0);
        if (hideable && polarity == Polarity.BUFF) {
            this.problems.warn(f.path() + ": hideable: only debuffs can be hidden (ignored)");
            hideable = false;
        }
        if (!hideable) {
            if (hideChance > 0.0) {
                this.problems.warn(f.path() + ": hide_chance: has no effect unless hideable is true (ignored)");
            }
            hideChance = 0.0;
        }
        EffectSpec base = this.effect(f, "effect");
        JsonArray tierList = f.optionalArray("tiers");
        boolean hasRarity = f.has("rarity");
        ArrayList<ModifierDefinition.Tier> tiers = new ArrayList<ModifierDefinition.Tier>();
        if (tierList != null && hasRarity) {
            throw new DataException(f.path() + ": use either 'rarity' or 'tiers', not both");
        }
        if (tierList != null) {
            if (tierList.isEmpty()) {
                throw new DataException(f.path() + ": tiers: must not be empty");
            }
            LinkedHashSet<Rarity> seen = new LinkedHashSet<Rarity>();
            for (int i = 0; i < tierList.size(); ++i) {
                JsonFields t = JsonFields.of(tierList.get(i), f.path() + ": tiers[" + i + "]");
                Rarity rarity = ContentParser.modifierRarity(t, "rarity");
                if (!seen.add(rarity)) {
                    throw new DataException(t.path() + ": rarity: duplicate tier '" + rarity.name().toLowerCase() + "'");
                }
                int tierWeight = t.integer("weight", weight, 1, 100000);
                JsonObject params = base.params();
                for (Map.Entry entry : t.raw().entrySet()) {
                    if (((String)entry.getKey()).equals("rarity") || ((String)entry.getKey()).equals("weight")) continue;
                    params.add((String)entry.getKey(), (JsonElement)entry.getValue());
                }
                t.markUsed((String[])t.raw().keySet().toArray(String[]::new));
                tiers.add(new ModifierDefinition.Tier(rarity, tierWeight, new EffectSpec(base.type(), params)));
            }
        } else if (hasRarity) {
            tiers.add(new ModifierDefinition.Tier(ContentParser.modifierRarity(f, "rarity"), weight, base));
        } else {
            throw new DataException(f.path() + ": rarity: required field is missing (or give a 'tiers' list)");
        }
        f.warnUnused(this.problems);
        return new ModifierDefinition(id, polarity, tiers, categories, weight, stacking, hideable, hideChance, enabled, tags, where);
    }

    private static Rarity modifierRarity(JsonFields f, String key) {
        Rarity r = f.enumValue(key, Rarity.class);
        if (r == Rarity.LEGENDARY) {
            throw new DataException(f.path() + ": " + key + ": modifiers cannot be legendary (legendary cards are hand-written combos)");
        }
        return r;
    }

    private LegendaryCombo combo(JsonElement element, String where, String ns) {
        JsonFields f = JsonFields.of(element, where);
        String id = ContentParser.id(f, ns);
        String nameKey = f.string("name_key", LangKeys.legendaryName(id));
        boolean enabled = f.bool("enabled", true);
        EffectSpec buff = this.effect(f, "buff");
        EffectSpec debuff = this.effect(f, "debuff");
        f.warnUnused(this.problems);
        return new LegendaryCombo(id, nameKey, buff, debuff, enabled, where);
    }

    private static interface EntryParser<T> {
        public T parse(JsonElement var1, String var2);
    }
}

