package dev.hungg.client.chaos;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;

public final class MislabeledHotbar extends ChaosCard {
   private static final int SCRAMBLED_TICKS = 400;
   private final int[] order = new int[9];
   private boolean scrambled;
   private int ticksLeft;

   MislabeledHotbar() {
      super("mislabeled_hotbar");
   }

   public int shownSlot(int slot) {
      return this.scrambled && this.active() && slot >= 0 && slot < 9 ? this.order[slot] : slot;
   }

   @Override
   protected void tick(Minecraft mc) {
      if (this.ticksLeft <= 0) {
         this.scrambled = false;
         this.ticksLeft = normalStretch();
      } else if (--this.ticksLeft <= 0) {
         if (this.scrambled) {
            this.scrambled = false;
            this.ticksLeft = normalStretch();
         } else {
            this.forceScramble();
         }
      }
   }

   @Override
   protected void idle() {
      this.scrambled = false;
      this.ticksLeft = 0;
   }

   private static int normalStretch() {
      return 900 + ThreadLocalRandom.current().nextInt(901);
   }

   public void forceScramble() {
      this.shuffle();
      this.scrambled = true;
      this.ticksLeft = 400;
   }

   private void shuffle() {
      ThreadLocalRandom random = ThreadLocalRandom.current();
      int i = 0;

      while (i < 9) {
         this.order[i] = i++;
      }

      for (int attempt = 0; attempt < 20; attempt++) {
         for (int ix = 8; ix > 0; ix--) {
            int j = random.nextInt(ix + 1);
            int tmp = this.order[ix];
            this.order[ix] = this.order[j];
            this.order[j] = tmp;
         }

         int moved = 0;

         for (int ix = 0; ix < 9; ix++) {
            if (this.order[ix] != ix) {
               moved++;
            }
         }

         if (moved >= 6) {
            return;
         }
      }
   }
}
