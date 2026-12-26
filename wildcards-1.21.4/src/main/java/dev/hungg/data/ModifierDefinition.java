package dev.hungg.data;

import dev.hungg.core.Rarity;
import java.util.List;
import java.util.Set;

public record ModifierDefinition(
   String id,
   Polarity polarity,
   List<ModifierDefinition.Tier> tiers,
   Set<Category> categories,
   int weight,
   Stacking stacking,
   boolean hideable,
   double hideChance,
   boolean enabled,
   Set<String> tags,
   String source
) {
   public ModifierDefinition {
      tiers = List.copyOf(tiers);
      categories = Set.copyOf(categories);
      tags = Set.copyOf(tags);
   }

   public boolean hasTag(String tag) {
      return this.tags.contains(tag);
   }

   public record Tier(Rarity rarity, int weight, EffectSpec effect) {
   }
}
