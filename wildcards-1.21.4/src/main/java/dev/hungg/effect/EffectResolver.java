package dev.hungg.effect;

import com.google.gson.JsonObject;
import dev.hungg.data.ContentRegistry;
import dev.hungg.data.EffectSpec;
import dev.hungg.data.LegendaryCombo;
import dev.hungg.data.ModifierDefinition;
import dev.hungg.data.Stacking;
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
      Map<String, EffectResolver.MutableResolved> out = new LinkedHashMap<>();

      for (RunState.AppliedCard card : run.applied()) {
         if (card.comboId() != null) {
            LegendaryCombo combo = content.combo(card.comboId()).orElse(null);
            if (combo == null) {
               warn.accept("Active legendary combo '" + card.comboId() + "' no longer exists; ignored");
            } else {
               add(out, combo.id() + "/buff", combo.buff(), Stacking.UNIQUE);
               add(out, combo.id() + "/debuff", combo.debuff(), Stacking.UNIQUE);
            }
         }

         addModifier(out, content, card, card.buffId(), warn);
         addModifier(out, content, card, card.debuffId(), warn);
      }

      Map<String, Resolved> result = new LinkedHashMap<>();
      out.forEach((key, m) -> result.put(key, new Resolved(key, m.type, m.stacking, m.applications)));
      return result;
   }

   private static void addModifier(
      Map<String, EffectResolver.MutableResolved> out, ContentRegistry content, RunState.AppliedCard card, String id, Consumer<String> warn
   ) {
      if (id != null) {
         ModifierDefinition def = content.modifier(id).orElse(null);
         if (def == null) {
            warn.accept("Active modifier '" + id + "' no longer exists; ignored");
         } else {
            ModifierDefinition.Tier tier = def.tiers().stream().filter(t -> t.rarity() == card.rarity()).findFirst().orElse(def.tiers().get(0));
            add(out, def.id(), tier.effect(), def.stacking());
         }
      }
   }

   private static void add(Map<String, EffectResolver.MutableResolved> out, String key, EffectSpec spec, Stacking stacking) {
      EffectResolver.MutableResolved m = out.get(key);
      if (m == null) {
         m = new EffectResolver.MutableResolved(spec.type(), stacking);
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
      final List<JsonObject> applications = new ArrayList<>();

      MutableResolved(String type, Stacking stacking) {
         this.type = type;
         this.stacking = stacking;
      }
   }
}
