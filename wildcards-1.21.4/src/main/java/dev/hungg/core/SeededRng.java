package dev.hungg.core;

public final class SeededRng {
   private SeededRng() {
   }

   public static SeededRng.Stream stream(long seed, int pickIndex, int slotIndex, int rerollIndex, SeededRng.Purpose purpose) {
      long h = mix(seed ^ -7046029254386353131L);
      h = mix(h ^ pickIndex * -4658895280553007687L);
      h = mix(h ^ (slotIndex + 1L) * -7723592293110705685L);
      h = mix(h ^ (rerollIndex + 1L) * -2960836687051489901L);
      h = mix(h ^ (purpose.id + 1L) * -49064778989728563L);
      return new SeededRng.Stream(h);
   }

   static long mix(long z) {
      z = (z ^ z >>> 30) * -4658895280553007687L;
      z = (z ^ z >>> 27) * -7723592293110705685L;
      return z ^ z >>> 31;
   }

   public enum Purpose {
      RARITY(1),
      LEGENDARY(2),
      BUFF(3),
      DEBUFF(4),
      HIDDEN(5),
      INTERVAL(6),
      TIEBREAK(7),
      WILD(8);

      final int id;

      Purpose(int id) {
         this.id = id;
      }
   }

   public static final class Stream {
      private long state;

      private Stream(long state) {
         this.state = state;
      }

      public long nextLong() {
         this.state += -7046029254386353131L;
         return SeededRng.mix(this.state);
      }

      public double nextDouble() {
         return (this.nextLong() >>> 11) * 1.110223E-16F;
      }

      public int nextInt(int bound) {
         if (bound <= 0) {
            throw new IllegalArgumentException("bound must be positive");
         } else {
            return (int)(this.nextDouble() * bound);
         }
      }
   }
}
