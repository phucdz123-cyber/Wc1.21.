package dev.hungg.core;

import java.util.Map;

public record GenerationConfig(RarityTable table, Map<Rarity, Integer> pityThresholds, double hideChanceMultiplier) {
   public GenerationConfig {
      pityThresholds = Map.copyOf(pityThresholds);
   }

   public static GenerationConfig defaults() {
      return new GenerationConfig(RarityTable.defaults(), Map.of(Rarity.UNCOMMON, 2, Rarity.RARE, 5, Rarity.EPIC, 10, Rarity.LEGENDARY, 20), 1.0);
   }
}
