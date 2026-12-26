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
import dev.hungg.state.RunState;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;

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
         return new CardView(
            Rarity.LEGENDARY,
            card.comboId(),
            "",
            "",
            false,
            combo == null ? List.of() : EffectTypes.describe(combo.buff()),
            combo == null ? List.of() : EffectTypes.describe(combo.debuff()),
            List.of(),
            List.of()
         );
      } else {
         ModifierDefinition buff = content.modifier(card.buffId()).orElse(null);
         ModifierDefinition debuff = content.modifier(card.debuffId()).orElse(null);
         boolean hide = card.hidden();
         return new CardView(
            card.rarity(),
            "",
            card.buffId(),
            hide ? "" : card.debuffId(),
            hide,
            buff == null ? List.of() : EffectTypes.describe(effectFor(buff, card.rarity())),
            !hide && debuff != null ? EffectTypes.describe(effectFor(debuff, card.rarity())) : List.of(),
            buff == null ? List.of() : categories(buff),
            !hide && debuff != null ? categories(debuff) : List.of()
         );
      }
   }

   public static List<ActiveEntry> active(RunState run, ContentRegistry content, UUID viewer) {
      Map<String, Resolved> resolved = EffectResolver.resolve(run, content, message -> {});
      List<ActiveEntry> out = new ArrayList<>();

      for (Resolved r : resolved.values()) {
         Views.JsonLast last = new Views.JsonLast(r);
         String key = r.key();
         if (!key.endsWith("/buff") && !key.endsWith("/debuff")) {
            ModifierDefinition def = content.modifier(key).orElse(null);
            if (def != null) {
               boolean scaling = def.hasTag("scaling");
               out.add(
                  new ActiveEntry(
                     0,
                     key,
                     def.polarity() == Polarity.DEBUFF,
                     rarityOf(run, key, def),
                     r.stacks(),
                     last.args(),
                     categories(def),
                     scaling,
                     scaling ? counter(run, key, viewer) : 0L
                  )
               );
            }
         } else {
            boolean buff = key.endsWith("/buff");
            String comboId = key.substring(0, key.length() - (buff ? "/buff" : "/debuff").length());
            out.add(new ActiveEntry(buff ? 1 : 2, comboId, !buff, Rarity.LEGENDARY, r.stacks(), last.args(), List.of(), false, 0L));
         }
      }

      out.sort(Comparator.comparing(ActiveEntry::debuff).thenComparing(e -> -e.rarity().ordinal()).thenComparing(ActiveEntry::id));
      return out;
   }

   private static Rarity rarityOf(RunState run, String id, ModifierDefinition def) {
      for (RunState.AppliedCard c : run.applied()) {
         if (id.equals(c.buffId()) || id.equals(c.debuffId())) {
            return c.rarity();
         }
      }

      return def.tiers().get(0).rarity();
   }

   private static long counter(RunState run, String id, UUID viewer) {
      long total = 0L;

      for (Entry<String, Long> e : run.scalingCounters().entrySet()) {
         if (e.getKey().startsWith(id + "/") && e.getKey().endsWith("/" + viewer)) {
            total += e.getValue();
         }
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
