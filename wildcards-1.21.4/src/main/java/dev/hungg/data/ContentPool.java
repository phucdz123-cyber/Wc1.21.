package dev.hungg.data;

import dev.hungg.core.Candidate;
import dev.hungg.core.CardPool;
import dev.hungg.core.Rarity;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

public final class ContentPool implements CardPool {
   private final ContentRegistry registry;
   private final Set<String> disabledIds;
   private final Set<Category> disabledCategories;
   private final Set<String> takenIds;
   private final Predicate<String> needsMet;

   public ContentPool(ContentRegistry registry, Set<String> disabledIds, Set<Category> disabledCategories, Set<String> takenIds, Predicate<String> needsMet) {
      this.registry = registry;
      this.disabledIds = disabledIds;
      this.disabledCategories = disabledCategories;
      this.takenIds = takenIds;
      this.needsMet = needsMet;
   }

   private boolean eligible(ModifierDefinition m) {
      if (m.enabled() && !this.disabledIds.contains(m.id())) {
         for (Category c : m.categories()) {
            if (this.disabledCategories.contains(c)) {
               return false;
            }
         }

         if (m.stacking() == Stacking.UNIQUE && this.takenIds.contains(m.id())) {
            return false;
         }

         for (String tag : m.tags()) {
            if (tag.startsWith("needs_") && !this.needsMet.test(tag)) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private List<Candidate> candidates(Polarity polarity, Rarity rarity) {
      List<Candidate> out = new ArrayList<>();

      for (ModifierDefinition m : this.registry.modifiers()) {
         if (m.polarity() == polarity && this.eligible(m)) {
            for (ModifierDefinition.Tier tier : m.tiers()) {
               if (tier.rarity() == rarity) {
                  out.add(new Candidate(m.id(), tier.weight(), m.hideChance()));
               }
            }
         }
      }

      return out;
   }

   @Override
   public List<Candidate> buffs(Rarity rarity) {
      return this.candidates(Polarity.BUFF, rarity);
   }

   @Override
   public List<Candidate> debuffs(Rarity rarity) {
      return this.candidates(Polarity.DEBUFF, rarity);
   }

   @Override
   public List<String> availableLegendaries() {
      return this.registry
         .combos()
         .stream()
         .filter(c -> c.enabled() && !this.disabledIds.contains(c.id()) && !this.takenIds.contains(c.id()))
         .map(LegendaryCombo::id)
         .toList();
   }
}
