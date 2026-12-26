package dev.hungg.core;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class RarityTable {
   private final List<RarityTable.Anchor> anchors;

   public RarityTable(List<RarityTable.Anchor> anchors) {
      if (anchors.isEmpty()) {
         throw new IllegalArgumentException("at least one anchor required");
      }

      for (int i = 1; i < anchors.size(); i++) {
         if (anchors.get(i).progress() <= anchors.get(i - 1).progress()) {
            throw new IllegalArgumentException("anchors must be strictly ascending by progress");
         }
      }

      this.anchors = List.copyOf(anchors);
   }

   public static RarityTable defaults() {
      return new RarityTable(
         List.of(
            new RarityTable.Anchor(0.0, new RarityTable.Chances(0.005, 0.06, 0.2, 0.45)),
            new RarityTable.Anchor(0.25, new RarityTable.Chances(0.015, 0.1015, 0.322, 0.5)),
            new RarityTable.Anchor(0.5, new RarityTable.Chances(0.025, 0.159, 0.4512, 0.5)),
            new RarityTable.Anchor(1.0, new RarityTable.Chances(0.05, 0.2316, 0.6575, 0.5))
         )
      );
   }

   public List<RarityTable.Anchor> anchors() {
      return this.anchors;
   }

   public RarityTable.Chances at(double progress) {
      double p = Double.isNaN(progress) ? 0.0 : Math.max(0.0, Math.min(1.0, progress));
      RarityTable.Anchor first = this.anchors.get(0);
      if (p <= first.progress()) {
         return first.chances();
      }

      for (int i = 1; i < this.anchors.size(); i++) {
         RarityTable.Anchor a = this.anchors.get(i - 1);
         RarityTable.Anchor b = this.anchors.get(i);
         if (p <= b.progress()) {
            double t = (p - a.progress()) / (b.progress() - a.progress());
            return RarityTable.Chances.lerp(a.chances(), b.chances(), t);
         }
      }

      return this.anchors.get(this.anchors.size() - 1).chances();
   }

   public static Rarity roll(RarityTable.Chances c, SeededRng.Stream rng) {
      if (rng.nextDouble() < c.legendary()) {
         return Rarity.LEGENDARY;
      } else if (rng.nextDouble() < c.epic()) {
         return Rarity.EPIC;
      } else if (rng.nextDouble() < c.rare()) {
         return Rarity.RARE;
      } else {
         return rng.nextDouble() < c.uncommon() ? Rarity.UNCOMMON : Rarity.COMMON;
      }
   }

   public record Anchor(double progress, RarityTable.Chances chances) {
   }

   public record Chances(double legendary, double epic, double rare, double uncommon) {
      public Chances(double legendary, double epic, double rare, double uncommon) {
         for (double c : new double[]{legendary, epic, rare, uncommon}) {
            if (!(c >= 0.0) || !(c <= 1.0)) {
               throw new IllegalArgumentException("chance out of [0,1]: " + c);
            }
         }

         this.legendary = legendary;
         this.epic = epic;
         this.rare = rare;
         this.uncommon = uncommon;
      }

      public Map<Rarity, Double> effective() {
         Map<Rarity, Double> out = new EnumMap<>(Rarity.class);
         double left = 1.0;
         out.put(Rarity.LEGENDARY, left * this.legendary);
         left *= 1.0 - this.legendary;
         out.put(Rarity.EPIC, left * this.epic);
         left *= 1.0 - this.epic;
         out.put(Rarity.RARE, left * this.rare);
         left *= 1.0 - this.rare;
         out.put(Rarity.UNCOMMON, left * this.uncommon);
         left *= 1.0 - this.uncommon;
         out.put(Rarity.COMMON, left);
         return out;
      }

      static RarityTable.Chances lerp(RarityTable.Chances a, RarityTable.Chances b, double t) {
         return new RarityTable.Chances(
            a.legendary + (b.legendary - a.legendary) * t,
            a.epic + (b.epic - a.epic) * t,
            a.rare + (b.rare - a.rare) * t,
            a.uncommon + (b.uncommon - a.uncommon) * t
         );
      }
   }
}
