package dev.hungg.config;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.hungg.core.Rarity;
import dev.hungg.core.RarityTable;
import dev.hungg.data.Category;
import dev.hungg.data.DataException;
import dev.hungg.data.DataProblems;
import dev.hungg.data.JsonFields;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.Map.Entry;
import java.util.function.Supplier;

public final class ConfigIo {
   private ConfigIo() {
   }

   public static WildcardsConfig loadOrCreate(Path file, DataProblems problems) {
      if (!Files.exists(file)) {
         try {
            Files.createDirectories(file.getParent());

            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
               w.write(toJsonString(WildcardsConfig.defaults()));
            }
         } catch (IOException e) {
            problems.error(file + ": could not write default config: " + e.getMessage());
         }

         return WildcardsConfig.defaults();
      } else {
         try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return parse(JsonParser.parseReader(r), file.getFileName().toString(), problems);
         } catch (IOException | RuntimeException e) {
            problems.error(file + ": could not read config (" + e.getMessage() + "); using defaults");
            return WildcardsConfig.defaults();
         }
      }
   }

   private static <T> T guard(DataProblems problems, T def, Supplier<T> read) {
      try {
         return read.get();
      } catch (DataException e) {
         problems.error(def == null ? e.getMessage() + " (ignored)" : e.getMessage() + " (using default " + def + ")");
         return def;
      }
   }

   public static WildcardsConfig parse(JsonElement root, String source, DataProblems problems) {
      WildcardsConfig d = WildcardsConfig.defaults();
      if (root != null && root.isJsonObject()) {
         JsonFields top = new JsonFields(root.getAsJsonObject(), source);
         JsonFields interval = section(top, "interval", source);
         int minS = guard(problems, d.intervalMinSeconds(), () -> interval.integer("min_seconds", d.intervalMinSeconds(), 1, 86400));
         int maxS = guard(problems, d.intervalMaxSeconds(), () -> interval.integer("max_seconds", d.intervalMaxSeconds(), 1, 86400));
         if (minS > maxS) {
            problems.error(source + ": interval: min_seconds (" + minS + ") is larger than max_seconds (" + maxS + "); using defaults");
            minS = d.intervalMinSeconds();
            maxS = d.intervalMaxSeconds();
         }

         double netherMul = guard(problems, d.netherIntervalMultiplier(), () -> interval.number("nether_multiplier", d.netherIntervalMultiplier(), 0.1, 100.0));
         double endMul = guard(problems, d.endIntervalMultiplier(), () -> interval.number("end_multiplier", d.endIntervalMultiplier(), 0.1, 100.0));
         interval.warnUnused(problems);
         JsonFields action = section(top, "action_triggers", source);
         int cooldown = guard(problems, d.actionCooldownSeconds(), () -> action.integer("cooldown_seconds", d.actionCooldownSeconds(), 0, 86400));
         Map<String, Double> chances = guard(problems, d.actionChances(), () -> doubleMap(action, "chances", 0.0, 1.0, d.actionChances()));
         action.warnUnused(problems);
         WildcardsConfig.MultiplayerScale dm = d.multiplayer();
         JsonFields mp = section(top, "multiplayer", source);
         double mpInterval = guard(problems, dm.interval(), () -> mp.number("interval_multiplier", dm.interval(), 0.1, 100.0));
         double mpChance = guard(problems, dm.actionChance(), () -> mp.number("action_chance_multiplier", dm.actionChance(), 0.0, 100.0));
         double mpCooldown = guard(problems, dm.cooldown(), () -> mp.number("cooldown_multiplier", dm.cooldown(), 0.0, 100.0));
         mp.warnUnused(problems);
         JsonFields queue = section(top, "queue", source);
         int cap = guard(problems, d.queueCap(), () -> queue.integer("cap", d.queueCap(), 0, 100));
         int delay = guard(problems, d.nextPickDelayTicks(), () -> queue.integer("next_pick_delay_ticks", d.nextPickDelayTicks(), 0, 24000));
         queue.warnUnused(problems);
         int vote = guard(problems, d.voteSeconds(), () -> top.integer("vote_seconds", d.voteSeconds(), 1, 600));
         JsonFields rerolls = section(top, "rerolls", source);
         int rStart = guard(problems, d.rerollStart(), () -> rerolls.integer("start", d.rerollStart(), 0, 1000));
         int rRegen = guard(problems, d.rerollRegenMinutes(), () -> rerolls.integer("regen_minutes", d.rerollRegenMinutes(), 0, 100000));
         int rNether = guard(problems, d.rerollOnNether(), () -> rerolls.integer("on_nether", d.rerollOnNether(), 0, 1000));
         int rEnd = guard(problems, d.rerollOnEnd(), () -> rerolls.integer("on_end", d.rerollOnEnd(), 0, 1000));
         int rCap = guard(problems, d.rerollCap(), () -> rerolls.integer("cap", d.rerollCap(), 0, 1000));
         rerolls.warnUnused(problems);
         JsonFields pity = section(top, "pity", source);
         Map<Rarity, Integer> thresholds = new LinkedHashMap<>();

         for (Rarity r : List.of(Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY)) {
            int def = d.pityThresholds().get(r);
            thresholds.put(r, guard(problems, def, () -> pity.integer(r.name().toLowerCase(Locale.ROOT), def, 0, 10000)));
         }

         pity.warnUnused(problems);
         List<RarityTable.Anchor> anchors = guard(problems, d.rarityAnchors(), () -> anchors(top, source, d.rarityAnchors()));
         Map<String, Double> progress = new LinkedHashMap<>(d.milestoneProgress());
         Map<String, List<Rarity>> guarantees = new LinkedHashMap<>(d.milestoneGuarantees());
         JsonFields milestones = section(top, "milestones", source);

         for (String id : new ArrayList(milestones.raw().keySet())) {
            guard(problems, null, () -> {
               JsonFields m = JsonFields.of(milestones.object(id), source + ": milestones." + id);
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

         JsonFields disabled = section(top, "disabled", source);
         Set<String> disabledIds = guard(problems, d.disabledModifiers(), () -> new LinkedHashSet<>(disabled.strings("modifiers")));
         Set<Category> disabledCats = guard(problems, d.disabledCategories(), () -> disabled.enums("categories", Category.class));
         disabled.warnUnused(problems);
         double hide = guard(problems, d.hideChanceMultiplier(), () -> top.number("hide_chance_multiplier", d.hideChanceMultiplier(), 0.0, 10.0));
         String language = guard(problems, d.language(), () -> top.string("language", d.language()));
         top.warnUnused(problems);
         return new WildcardsConfig(
            minS,
            maxS,
            netherMul,
            endMul,
            cooldown,
            chances,
            new WildcardsConfig.MultiplayerScale(mpInterval, mpChance, mpCooldown),
            cap,
            delay,
            vote,
            rStart,
            rRegen,
            rNether,
            rEnd,
            rCap,
            thresholds,
            anchors,
            progress,
            guarantees,
            disabledIds,
            disabledCats,
            hide,
            language
         );
      } else {
         problems.error(source + ": expected a JSON object; using defaults");
         return d;
      }
   }

   private static JsonFields section(JsonFields parent, String key, String source) {
      JsonObject obj;
      try {
         obj = parent.optionalObject(key);
      } catch (DataException e) {
         obj = null;
      }

      return new JsonFields(obj == null ? new JsonObject() : obj, source + ": " + key);
   }

   private static Map<String, Double> doubleMap(JsonFields f, String key, double min, double max, Map<String, Double> def) {
      JsonObject obj = f.optionalObject(key);
      Map<String, Double> out = new LinkedHashMap<>();
      if (obj == null) {
         return new LinkedHashMap<>(def);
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

      List<RarityTable.Anchor> out = new ArrayList<>();

      for (int i = 0; i < arr.size(); i++) {
         JsonFields a = JsonFields.of(arr.get(i), source + ": rarity_anchors[" + i + "]");
         double p = a.number("progress", 0.0, 0.0, 1.0);
         out.add(
            new RarityTable.Anchor(
               p,
               new RarityTable.Chances(
                  a.number("legendary", 0.0, 0.0, 1.0), a.number("epic", 0.0, 0.0, 1.0), a.number("rare", 0.0, 0.0, 1.0), a.number("uncommon", 0.0, 0.0, 1.0)
               )
            )
         );
      }

      try {
         new RarityTable(out);
         return out;
      } catch (IllegalArgumentException e) {
         throw new DataException(source + ": rarity_anchors: " + e.getMessage());
      }
   }

   public static JsonObject toJson(WildcardsConfig c) {
      JsonObject o = new JsonObject();
      JsonObject interval = new JsonObject();
      interval.addProperty("min_seconds", c.intervalMinSeconds());
      interval.addProperty("max_seconds", c.intervalMaxSeconds());
      interval.addProperty("nether_multiplier", c.netherIntervalMultiplier());
      interval.addProperty("end_multiplier", c.endIntervalMultiplier());
      o.add("interval", interval);
      JsonObject action = new JsonObject();
      action.addProperty("cooldown_seconds", c.actionCooldownSeconds());
      JsonObject chances = new JsonObject();
      new TreeMap<>(c.actionChances()).forEach(chances::addProperty);
      action.add("chances", chances);
      o.add("action_triggers", action);
      JsonObject mp = new JsonObject();
      mp.addProperty("interval_multiplier", c.multiplayer().interval());
      mp.addProperty("action_chance_multiplier", c.multiplayer().actionChance());
      mp.addProperty("cooldown_multiplier", c.multiplayer().cooldown());
      o.add("multiplayer", mp);
      JsonObject queue = new JsonObject();
      queue.addProperty("cap", c.queueCap());
      queue.addProperty("next_pick_delay_ticks", c.nextPickDelayTicks());
      o.add("queue", queue);
      o.addProperty("vote_seconds", c.voteSeconds());
      JsonObject rerolls = new JsonObject();
      rerolls.addProperty("start", c.rerollStart());
      rerolls.addProperty("regen_minutes", c.rerollRegenMinutes());
      rerolls.addProperty("on_nether", c.rerollOnNether());
      rerolls.addProperty("on_end", c.rerollOnEnd());
      rerolls.addProperty("cap", c.rerollCap());
      o.add("rerolls", rerolls);
      JsonObject pity = new JsonObject();

      for (Rarity r : List.of(Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY)) {
         pity.addProperty(r.name().toLowerCase(Locale.ROOT), c.pityThresholds().get(r));
      }

      o.add("pity", pity);
      JsonArray anchors = new JsonArray();

      for (RarityTable.Anchor a : c.rarityAnchors()) {
         JsonObject j = new JsonObject();
         j.addProperty("progress", a.progress());
         j.addProperty("legendary", a.chances().legendary());
         j.addProperty("epic", a.chances().epic());
         j.addProperty("rare", a.chances().rare());
         j.addProperty("uncommon", a.chances().uncommon());
         anchors.add(j);
      }

      o.add("rarity_anchors", anchors);
      JsonObject milestones = new JsonObject();

      for (Entry<String, Double> e : c.milestoneProgress().entrySet().stream().sorted(Entry.comparingByValue()).toList()) {
         JsonObject m = new JsonObject();
         m.addProperty("progress", e.getValue());
         List<Rarity> g = c.milestoneGuarantees().get(e.getKey());
         if (g != null) {
            JsonArray arr = new JsonArray();
            g.forEach(r -> arr.add(r.name().toLowerCase(Locale.ROOT)));
            m.add("guarantee", arr);
         }

         milestones.add(e.getKey(), m);
      }

      o.add("milestones", milestones);
      JsonObject disabled = new JsonObject();
      JsonArray ids = new JsonArray();
      c.disabledModifiers().stream().sorted().forEach(ids::add);
      JsonArray cats = new JsonArray();
      c.disabledCategories().stream().map(x -> x.name().toLowerCase(Locale.ROOT)).sorted().forEach(cats::add);
      disabled.add("modifiers", ids);
      disabled.add("categories", cats);
      o.add("disabled", disabled);
      o.addProperty("hide_chance_multiplier", c.hideChanceMultiplier());
      o.addProperty("language", c.language());
      return o;
   }

   public static String save(Path file, WildcardsConfig c) {
      try {
         Files.createDirectories(file.getParent());

         try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            w.write(toJsonString(c));
         }

         return null;
      } catch (IOException e) {
         return e.getMessage();
      }
   }

   public static String toJsonString(WildcardsConfig c) {
      return new GsonBuilder().setPrettyPrinting().create().toJson(toJson(c)) + "\n";
   }
}
