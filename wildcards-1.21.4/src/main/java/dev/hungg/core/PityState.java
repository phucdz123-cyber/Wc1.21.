package dev.hungg.core;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

public record PityState(int uncommon, int rare, int epic, int legendary) {
   public static final PityState ZERO = new PityState(0, 0, 0, 0);

   public int counter(Rarity tier) {
      return switch (tier) {
         case UNCOMMON -> this.uncommon;
         case RARE -> this.rare;
         case EPIC -> this.epic;
         case LEGENDARY -> this.legendary;
         case COMMON -> 0;
      };
   }

   public PityState after(List<Rarity> offered) {
      return new PityState(
         this.next(Rarity.UNCOMMON, offered), this.next(Rarity.RARE, offered), this.next(Rarity.EPIC, offered), this.next(Rarity.LEGENDARY, offered)
      );
   }

   private int next(Rarity tier, List<Rarity> offered) {
      for (Rarity r : offered) {
         if (r.atLeast(tier)) {
            return 0;
         }
      }

      return this.counter(tier) + 1;
   }

   public List<Rarity> due(Map<Rarity, Integer> thresholds) {
      return Stream.of(Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC, Rarity.LEGENDARY)
         .filter(t -> thresholds.getOrDefault(t, 0) > 0 && this.counter(t) >= thresholds.get(t))
         .toList();
   }
}
