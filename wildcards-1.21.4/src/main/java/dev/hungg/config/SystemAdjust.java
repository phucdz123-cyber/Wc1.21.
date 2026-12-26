package dev.hungg.config;

public record SystemAdjust(double rarityBoost, int pityDelta, double intervalDelta, int rerollCapDelta, int voteSecondsDelta) {
   public static final SystemAdjust NONE = new SystemAdjust(0.0, 0, 0.0, 0, 0);

   public SystemAdjust plus(SystemAdjust other) {
      return new SystemAdjust(
         this.rarityBoost + other.rarityBoost,
         this.pityDelta + other.pityDelta,
         this.intervalDelta + other.intervalDelta,
         this.rerollCapDelta + other.rerollCapDelta,
         this.voteSecondsDelta + other.voteSecondsDelta
      );
   }

   public boolean isNone() {
      return this.equals(NONE);
   }
}
