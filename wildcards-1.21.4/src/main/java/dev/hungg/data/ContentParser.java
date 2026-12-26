package dev.hungg.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.hungg.core.Rarity;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.Map.Entry;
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

   private <T> List<T> parseAll(JsonElement root, String source, ContentParser.EntryParser<T> parser) {
      List<T> out = new ArrayList<>();
      List<JsonElement> entries = new ArrayList<>();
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

      for (int i = 0; i < entries.size(); i++) {
         String where = grouped ? source + "[" + i + "]" : source;

         try {
            out.add(parser.parse(entries.get(i), where));
         } catch (DataException e) {
            this.problems.error(e.getMessage());
         } catch (RuntimeException e) {
            this.problems.error(where + ": unexpected problem: " + e);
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
      String id = f.string("id");
      if (id.indexOf(58) < 0) {
         id = defaultNamespace + ":" + id;
      }

      if (!ID.matcher(id).matches()) {
         throw new DataException(f.path() + ": id: '" + id + "' is not a valid id (use lowercase letters, digits and _ . - in 'namespace:name')");
      }

      f.label(id);
      return id;
   }

   private EffectSpec effect(JsonFields f, String key) {
      JsonObject obj = f.object(key);
      JsonElement type = obj.get("type");
      if (type != null && type.isJsonPrimitive() && type.getAsJsonPrimitive().isString()) {
         String name = type.getAsString();
         if (!this.knownEffects.contains(name)) {
            throw new DataException(
               f.path() + ": " + key + ".type: unknown effect type '" + name + "' (known: " + String.join(", ", new TreeSet<>(this.knownEffects)) + ")"
            );
         }

         JsonObject params = obj.deepCopy();
         params.remove("type");
         return new EffectSpec(name, params);
      } else {
         throw new DataException(f.path() + ": " + key + ".type: required field is missing (a registered effect type)");
      }
   }

   private ModifierDefinition modifier(JsonElement element, String where, String ns) {
      JsonFields f = JsonFields.of(element, where);
      String id = id(f, ns);
      Polarity polarity = f.enumValue("polarity", Polarity.class);
      Set<Category> categories = f.enums("categories", Category.class);
      if (categories.isEmpty()) {
         throw new DataException(f.path() + ": categories: at least one is required (" + JsonFields.names(Category.class) + ")");
      }

      int weight = f.integer("weight", 10, 1, 100000);
      Stacking stacking = f.enumValue("stacking", Stacking.class, Stacking.ADDITIVE);
      boolean enabled = f.bool("enabled", true);
      Set<String> tags = new LinkedHashSet<>(f.strings("tags"));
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
      List<ModifierDefinition.Tier> tiers = new ArrayList<>();
      if (tierList != null && hasRarity) {
         throw new DataException(f.path() + ": use either 'rarity' or 'tiers', not both");
      }

      if (tierList != null) {
         if (tierList.isEmpty()) {
            throw new DataException(f.path() + ": tiers: must not be empty");
         }

         Set<Rarity> seen = new LinkedHashSet<>();

         for (int i = 0; i < tierList.size(); i++) {
            JsonFields t = JsonFields.of(tierList.get(i), f.path() + ": tiers[" + i + "]");
            Rarity rarity = modifierRarity(t, "rarity");
            if (!seen.add(rarity)) {
               throw new DataException(t.path() + ": rarity: duplicate tier '" + rarity.name().toLowerCase() + "'");
            }

            int tierWeight = t.integer("weight", weight, 1, 100000);
            JsonObject params = base.params();

            for (Entry<String, JsonElement> entry : t.raw().entrySet()) {
               if (!entry.getKey().equals("rarity") && !entry.getKey().equals("weight")) {
                  params.add(entry.getKey(), entry.getValue());
               }
            }

            t.markUsed(t.raw().keySet().toArray(String[]::new));
            tiers.add(new ModifierDefinition.Tier(rarity, tierWeight, new EffectSpec(base.type(), params)));
         }
      } else {
         if (!hasRarity) {
            throw new DataException(f.path() + ": rarity: required field is missing (or give a 'tiers' list)");
         }

         tiers.add(new ModifierDefinition.Tier(modifierRarity(f, "rarity"), weight, base));
      }

      f.warnUnused(this.problems);
      return new ModifierDefinition(id, polarity, tiers, categories, weight, stacking, hideable, hideChance, enabled, tags, where);
   }

   private static Rarity modifierRarity(JsonFields f, String key) {
      Rarity r = f.enumValue(key, Rarity.class);
      if (r == Rarity.LEGENDARY) {
         throw new DataException(f.path() + ": " + key + ": modifiers cannot be legendary (legendary cards are hand-written combos)");
      } else {
         return r;
      }
   }

   private LegendaryCombo combo(JsonElement element, String where, String ns) {
      JsonFields f = JsonFields.of(element, where);
      String id = id(f, ns);
      String nameKey = f.string("name_key", LangKeys.legendaryName(id));
      boolean enabled = f.bool("enabled", true);
      EffectSpec buff = this.effect(f, "buff");
      EffectSpec debuff = this.effect(f, "debuff");
      f.warnUnused(this.problems);
      return new LegendaryCombo(id, nameKey, buff, debuff, enabled, where);
   }

   private interface EntryParser<T> {
      T parse(JsonElement var1, String var2);
   }
}
