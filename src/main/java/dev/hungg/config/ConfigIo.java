/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.GsonBuilder
 *  com.google.gson.JsonArray
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 *  com.google.gson.JsonParser
 */
package dev.hungg.config;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.hungg.config.WildcardsConfig;
import dev.hungg.core.Rarity;
import dev.hungg.core.RarityTable;
import dev.hungg.data.Category;
import dev.hungg.data.DataException;
import dev.hungg.data.DataProblems;
import dev.hungg.data.JsonFields;
import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;

public final class ConfigIo {
    private ConfigIo() {
    }

    public static WildcardsConfig loadOrCreate(Path file, DataProblems problems) {
        WildcardsConfig wildcardsConfig;
        block18: {
            if (!Files.exists(file, new LinkOption[0])) {
                try {
                    Files.createDirectories(file.getParent(), new FileAttribute[0]);
                    try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8, new OpenOption[0]);){
                        w.write(ConfigIo.toJsonString(WildcardsConfig.defaults()));
                    }
                }
                catch (IOException e) {
                    problems.error(String.valueOf(file) + ": could not write default config: " + e.getMessage());
                }
                return WildcardsConfig.defaults();
            }
            BufferedReader r = Files.newBufferedReader(file, StandardCharsets.UTF_8);
            try {
                wildcardsConfig = ConfigIo.parse(JsonParser.parseReader((Reader)r), file.getFileName().toString(), problems);
                if (r == null) break block18;
            }
            catch (Throwable throwable) {
                try {
                    if (r != null) {
                        try {
                            ((Reader)r).close();
                        }
                        catch (Throwable throwable2) {
                            throwable.addSuppressed(throwable2);
                        }
                    }
                    throw throwable;
                }
                catch (IOException | RuntimeException e) {
                    problems.error(String.valueOf(file) + ": could not read config (" + e.getMessage() + "); using defaults");
                    return WildcardsConfig.defaults();
                }
            }
            ((Reader)r).close();
        }
        return wildcardsConfig;
    }

    private static <T> T guard(DataProblems problems, T def, Supplier<T> read) {
        try {
            return read.get();
        }
        catch (DataException e) {
            problems.error(def == null ? e.getMessage() + " (ignored)" : e.getMessage() + " (using default " + String.valueOf(def) + ")");
            return def;
        }
    }

    public static WildcardsConfig parse(JsonElement root, String source, DataProblems problems) {
        int maxS;
        WildcardsConfig d = WildcardsConfig.defaults();
        if (root == null || !root.isJsonObject()) {
            problems.error(source + ": expected a JSON object; using defaults");
            return d;
        }
        JsonFields top = new JsonFields(root.getAsJsonObject(), source);
        JsonFields interval = ConfigIo.section(top, "interval", source);
        int minS = ConfigIo.guard(problems, d.intervalMinSeconds(), () -> interval.integer("min_seconds", d.intervalMinSeconds(), 1, 86400));
        if (minS > (maxS = ConfigIo.guard(problems, d.intervalMaxSeconds(), () -> interval.integer("max_seconds", d.intervalMaxSeconds(), 1, 86400)).intValue())) {
            problems.error(source + ": interval: min_seconds (" + minS + ") is larger than max_seconds (" + maxS + "); using defaults");
            minS = d.intervalMinSeconds();
            maxS = d.intervalMaxSeconds();
        }
        double netherMul = ConfigIo.guard(problems, d.netherIntervalMultiplier(), () -> interval.number("nether_multiplier", d.netherIntervalMultiplier(), 0.1, 100.0));
        double endMul = ConfigIo.guard(problems, d.endIntervalMultiplier(), () -> interval.number("end_multiplier", d.endIntervalMultiplier(), 0.1, 100.0));
        interval.warnUnused(problems);
        JsonFields action = ConfigIo.section(top, "action_triggers", source);
        int cooldown = ConfigIo.guard(problems, d.actionCooldownSeconds(), () -> action.integer("cooldown_seconds", d.actionCooldownSeconds(), 0, 86400));
        Map chances = ConfigIo.guard(problems, d.actionChances(), () -> ConfigIo.doubleMap(action, "chances", 0.0, 1.0, d.actionChances()));
        action.warnUnused(problems);
        WildcardsConfig.MultiplayerScale dm = d.multiplayer();
        JsonFields mp = ConfigIo.section(top, "multiplayer", source);
        double mpInterval = ConfigIo.guard(problems, dm.interval(), () -> mp.number("interval_multiplier", dm.interval(), 0.1, 100.0));
        double mpChance = ConfigIo.guard(problems, dm.actionChance(), () -> mp.number("action_chance_multiplier", dm.actionChance(), 0.0, 100.0));
        double mpCooldown = ConfigIo.guard(problems, dm.cooldown(), () -> mp.number("cooldown_multiplier", dm.cooldown(), 0.0, 100.0));
        mp.warnUnused(problems);
        JsonFields queue = ConfigIo.section(top, "queue", source);
        int cap = ConfigIo.guard(problems, d.queueCap(), () -> queue.integer("cap", d.queueCap(), 0, 100));
        int delay = ConfigIo.guard(problems, d.nextPickDelayTicks(), () -> queue.integer("next_pick_delay_ticks", d.nextPickDelayTicks(), 0, 24000));
        queue.warnUnused(problems);
        int vote = ConfigIo.guard(problems, d.voteSeconds(), () -> top.integer("vote_seconds", d.voteSeconds(), 1, 600));
        JsonFields rerolls = ConfigIo.section(top, "rerolls", source);
        int rStart = ConfigIo.guard(problems, d.rerollStart(), () -> rerolls.integer("start", d.rerollStart(), 0, 1000));
        int rRegen = ConfigIo.guard(problems, d.rerollRegenMinutes(), () -> rerolls.integer("regen_minutes", d.rerollRegenMinutes(), 0, 100000));
        int rNether = ConfigIo.guard(problems, d.rerollOnNether(), () -> rerolls.integer("on_nether", d.rerollOnNether(), 0, 1000));
        int rEnd = ConfigIo.guard(problems, d.rerollOnEnd(), () -> rerolls.integer("on_end", d.rerollOnEnd(), 0, 1000));
        int rCap = ConfigIo.guard(problems, d.rerollCap(), () -> rerolls.integer("cap", d.rerollCap(), 0, 1000));
        rerolls.warnUnused(problems);
        JsonFields pity = ConfigIo.section(top, "pity", source);
        LinkedHashMap<Rarity, Integer> thresholds = new LinkedHashMap<Rarity, Integer>();
        for (Rarity r : List.of(Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY)) {
            int def = d.pityThresholds().get((Object)r);
            thresholds.put(r, ConfigIo.guard(problems, def, () -> pity.integer(r.name().toLowerCase(Locale.ROOT), def, 0, 10000)));
        }
        pity.warnUnused(problems);
        List anchors = ConfigIo.guard(problems, d.rarityAnchors(), () -> ConfigIo.anchors(top, source, d.rarityAnchors()));
        LinkedHashMap<String, Double> progress = new LinkedHashMap<String, Double>(d.milestoneProgress());
        LinkedHashMap<String, List<Rarity>> guarantees = new LinkedHashMap<String, List<Rarity>>(d.milestoneGuarantees());
        JsonFields milestones = ConfigIo.section(top, "milestones", source);
        for (String id : new ArrayList(milestones.raw().keySet())) {
            ConfigIo.guard(problems, null, () -> {
                JsonFields m = JsonFields.of((JsonElement)milestones.object(id), source + ": milestones." + id);
                progress.put(id, m.number("progress", progress.getOrDefault(id, 0.0), 0.0, 1.0));
                if (m.has("guarantee")) {
                    List<Rarity> g = m.enumList("guarantee", Rarity.class).stream().filter(r -> r != Rarity.COMMON).toList();
                    if (g.isEmpty()) {
                        guarantees.remove(id);
                    } else {
                        guarantees.put(id, g);
                    }
                } else {
                    guarantees.remove(id);
                }
                m.warnUnused(problems);
                return null;
            });
        }
        JsonFields disabled = ConfigIo.section(top, "disabled", source);
        Set disabledIds = ConfigIo.guard(problems, d.disabledModifiers(), () -> new LinkedHashSet<String>(disabled.strings("modifiers")));
        Set disabledCats = ConfigIo.guard(problems, d.disabledCategories(), () -> disabled.enums("categories", Category.class));
        disabled.warnUnused(problems);
        double hide = ConfigIo.guard(problems, d.hideChanceMultiplier(), () -> top.number("hide_chance_multiplier", d.hideChanceMultiplier(), 0.0, 10.0));
        String language = ConfigIo.guard(problems, d.language(), () -> top.string("language", d.language()));
        top.warnUnused(problems);
        return new WildcardsConfig(minS, maxS, netherMul, endMul, cooldown, chances, new WildcardsConfig.MultiplayerScale(mpInterval, mpChance, mpCooldown), cap, delay, vote, rStart, rRegen, rNether, rEnd, rCap, thresholds, anchors, progress, guarantees, disabledIds, disabledCats, hide, language);
    }

    private static JsonFields section(JsonFields parent, String key, String source) {
        JsonObject obj;
        try {
            obj = parent.optionalObject(key);
        }
        catch (DataException e) {
            obj = null;
        }
        return new JsonFields(obj == null ? new JsonObject() : obj, source + ": " + key);
    }

    private static Map<String, Double> doubleMap(JsonFields f, String key, double min, double max, Map<String, Double> def) {
        JsonObject obj = f.optionalObject(key);
        LinkedHashMap<String, Double> out = new LinkedHashMap<String, Double>();
        if (obj == null) {
            return new LinkedHashMap<String, Double>(def);
        }
        JsonFields inner = new JsonFields(obj, f.path() + ": " + key);
        for (String k : obj.keySet()) {
            out.put(k, inner.number(k, 0.0, min, max));
        }
        return out;
    }

    private static List<RarityTable.Anchor> anchors(JsonFields top, String source, List<RarityTable.Anchor> def) {
        JsonArray arr = top.optionalArray("rarity_anchors");
        if (arr == null) {
            return def;
        }
        ArrayList<RarityTable.Anchor> out = new ArrayList<RarityTable.Anchor>();
        for (int i = 0; i < arr.size(); ++i) {
            JsonFields a = JsonFields.of(arr.get(i), source + ": rarity_anchors[" + i + "]");
            double p = a.number("progress", 0.0, 0.0, 1.0);
            out.add(new RarityTable.Anchor(p, new RarityTable.Chances(a.number("legendary", 0.0, 0.0, 1.0), a.number("epic", 0.0, 0.0, 1.0), a.number("rare", 0.0, 0.0, 1.0), a.number("uncommon", 0.0, 0.0, 1.0))));
        }
        try {
            new RarityTable(out);
        }
        catch (IllegalArgumentException e) {
            throw new DataException(source + ": rarity_anchors: " + e.getMessage());
        }
        return out;
    }

    public static JsonObject toJson(WildcardsConfig c) {
        JsonObject o = new JsonObject();
        JsonObject interval = new JsonObject();
        interval.addProperty("min_seconds", (Number)c.intervalMinSeconds());
        interval.addProperty("max_seconds", (Number)c.intervalMaxSeconds());
        interval.addProperty("nether_multiplier", (Number)c.netherIntervalMultiplier());
        interval.addProperty("end_multiplier", (Number)c.endIntervalMultiplier());
        o.add("interval", (JsonElement)interval);
        JsonObject action = new JsonObject();
        action.addProperty("cooldown_seconds", (Number)c.actionCooldownSeconds());
        JsonObject chances = new JsonObject();
        new TreeMap<String, Double>(c.actionChances()).forEach((arg_0, arg_1) -> ((JsonObject)chances).addProperty(arg_0, arg_1));
        action.add("chances", (JsonElement)chances);
        o.add("action_triggers", (JsonElement)action);
        JsonObject mp = new JsonObject();
        mp.addProperty("interval_multiplier", (Number)c.multiplayer().interval());
        mp.addProperty("action_chance_multiplier", (Number)c.multiplayer().actionChance());
        mp.addProperty("cooldown_multiplier", (Number)c.multiplayer().cooldown());
        o.add("multiplayer", (JsonElement)mp);
        JsonObject queue = new JsonObject();
        queue.addProperty("cap", (Number)c.queueCap());
        queue.addProperty("next_pick_delay_ticks", (Number)c.nextPickDelayTicks());
        o.add("queue", (JsonElement)queue);
        o.addProperty("vote_seconds", (Number)c.voteSeconds());
        JsonObject rerolls = new JsonObject();
        rerolls.addProperty("start", (Number)c.rerollStart());
        rerolls.addProperty("regen_minutes", (Number)c.rerollRegenMinutes());
        rerolls.addProperty("on_nether", (Number)c.rerollOnNether());
        rerolls.addProperty("on_end", (Number)c.rerollOnEnd());
        rerolls.addProperty("cap", (Number)c.rerollCap());
        o.add("rerolls", (JsonElement)rerolls);
        JsonObject pity = new JsonObject();
        for (Rarity rarity : List.of(Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY)) {
            pity.addProperty(rarity.name().toLowerCase(Locale.ROOT), (Number)c.pityThresholds().get((Object)rarity));
        }
        o.add("pity", (JsonElement)pity);
        JsonArray anchors = new JsonArray();
        for (RarityTable.Anchor anchor : c.rarityAnchors()) {
            JsonObject jsonObject = new JsonObject();
            jsonObject.addProperty("progress", (Number)anchor.progress());
            jsonObject.addProperty("legendary", (Number)anchor.chances().legendary());
            jsonObject.addProperty("epic", (Number)anchor.chances().epic());
            jsonObject.addProperty("rare", (Number)anchor.chances().rare());
            jsonObject.addProperty("uncommon", (Number)anchor.chances().uncommon());
            anchors.add((JsonElement)jsonObject);
        }
        o.add("rarity_anchors", (JsonElement)anchors);
        JsonObject jsonObject = new JsonObject();
        for (Map.Entry entry : c.milestoneProgress().entrySet().stream().sorted(Map.Entry.comparingByValue()).toList()) {
            JsonObject m = new JsonObject();
            m.addProperty("progress", (Number)entry.getValue());
            List<Rarity> g = c.milestoneGuarantees().get(entry.getKey());
            if (g != null) {
                JsonArray arr = new JsonArray();
                g.forEach(r -> arr.add(r.name().toLowerCase(Locale.ROOT)));
                m.add("guarantee", (JsonElement)arr);
            }
            jsonObject.add((String)entry.getKey(), (JsonElement)m);
        }
        o.add("milestones", (JsonElement)jsonObject);
        JsonObject jsonObject2 = new JsonObject();
        JsonArray jsonArray = new JsonArray();
        c.disabledModifiers().stream().sorted().forEach(arg_0 -> ((JsonArray)jsonArray).add(arg_0));
        JsonArray cats = new JsonArray();
        c.disabledCategories().stream().map(x -> x.name().toLowerCase(Locale.ROOT)).sorted().forEach(arg_0 -> ((JsonArray)cats).add(arg_0));
        jsonObject2.add("modifiers", (JsonElement)jsonArray);
        jsonObject2.add("categories", (JsonElement)cats);
        o.add("disabled", (JsonElement)jsonObject2);
        o.addProperty("hide_chance_multiplier", (Number)c.hideChanceMultiplier());
        o.addProperty("language", c.language());
        return o;
    }

    public static String save(Path file, WildcardsConfig c) {
        try {
            Files.createDirectories(file.getParent(), new FileAttribute[0]);
            try (BufferedWriter w = Files.newBufferedWriter(file, StandardCharsets.UTF_8, new OpenOption[0]);){
                w.write(ConfigIo.toJsonString(c));
            }
            return null;
        }
        catch (IOException e) {
            return e.getMessage();
        }
    }

    public static String toJsonString(WildcardsConfig c) {
        return new GsonBuilder().setPrettyPrinting().create().toJson((JsonElement)ConfigIo.toJson(c)) + "\n";
    }
}

