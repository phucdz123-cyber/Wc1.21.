package dev.hungg.client.chaos;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Util;

public final class AustraliaMode extends ChaosCard {
   private static final int NORMAL_TICKS = 1800;
   private static final int FLIPPED_TICKS = 600;
   private static final long TURN_MS = 500L;
   private int ticks;
   private boolean flipped;
   private long changedAt = -500L;

   AustraliaMode() {
      super("australia_mode");
   }

   @Override
   protected void tick(Minecraft mc) {
      if (++this.ticks >= (this.flipped ? 600 : 1800)) {
         this.ticks = 0;
         this.flipped = !this.flipped;
         this.changedAt = Util.getMillis();
      }
   }

   @Override
   protected void idle() {
      this.ticks = 0;
      this.flipped = false;
      this.changedAt = -500L;
   }

   public float roll() {
      if (!this.active()) {
         return 0.0F;
      }

      float progress = Math.min(1.0F, (float)(Util.getMillis() - this.changedAt) / 500.0F);
      progress = progress * progress * (3.0F - 2.0F * progress);
      return (float) Math.PI * (this.flipped ? progress : 1.0F - progress);
   }

   public void forceFlip() {
      this.ticks = 0;
      this.flipped = !this.flipped;
      this.changedAt = Util.getMillis();
   }
}
