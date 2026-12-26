package dev.hungg.core;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class OddsSimulator {
   private OddsSimulator() {
   }

   public static OddsSimulator.Result simulate(GenerationConfig config, CardPool pool, long seed, double progress, int picks) {
      CardGenerator generator = new CardGenerator(config);
      Map<Rarity, Integer> cards = new EnumMap<>(Rarity.class);
      Map<Rarity, Integer> atLeast = new EnumMap<>(Rarity.class);
      Map<Rarity, Integer> pityForced = new EnumMap<>(Rarity.class);
      PityState pity = PityState.ZERO;

      for (int pick = 0; pick < picks; pick++) {
         for (Rarity due : pity.due(config.pityThresholds())) {
            pityForced.merge(due, 1, Integer::sum);
         }

         List<Card> offered = generator.generate(new CardGenerator.PickContext(seed, pick, progress, Rarity.COMMON, pity), pool);
         Rarity best = Rarity.COMMON;

         for (Card c : offered) {
            cards.merge(c.rarity(), 1, Integer::sum);
            if (c.rarity().compareTo(best) > 0) {
               best = c.rarity();
            }
         }

         for (Rarity r : Rarity.values()) {
            if (best.atLeast(r)) {
               atLeast.merge(r, 1, Integer::sum);
            }
         }

         pity = pity.after(offered.stream().map(Card::rarity).toList());
      }

      return new OddsSimulator.Result(picks, cards, atLeast, pityForced);
   }

   public record Result(int picks, Map<Rarity, Integer> cards, Map<Rarity, Integer> picksWithAtLeast, Map<Rarity, Integer> pityForced) {
      public double cardShare(Rarity rarity) {
         return (double)this.cards.getOrDefault(rarity, 0).intValue() / (this.picks * 3);
      }

      public double pickShare(Rarity rarity) {
         return (double)this.picksWithAtLeast.getOrDefault(rarity, 0).intValue() / this.picks;
      }
   }
}
