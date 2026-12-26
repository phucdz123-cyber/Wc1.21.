package dev.hungg.client.chaos;

import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class AGuest extends ChaosCard {
   private int ticks = -1;
   private boolean here;

   AGuest() {
      super("a_guest");
   }

   @Override
   protected void tick(Minecraft mc) {
      if (mc.player != null) {
         if (this.ticks < 0) {
            this.ticks = 2400 + ThreadLocalRandom.current().nextInt(3600);
         }

         if (--this.ticks <= 0) {
            this.here = !this.here;
            Component name = Component.literal("Herobrine");
            mc.gui
               .hud
               .getChat()
               .addClientSystemMessage(
                  Component.translatable(this.here ? "multiplayer.player.joined" : "multiplayer.player.left", new Object[]{name})
                     .withStyle(ChatFormatting.YELLOW)
               );
            ThreadLocalRandom random = ThreadLocalRandom.current();
            this.ticks = this.here ? 200 + random.nextInt(600) : 2400 + random.nextInt(3600);
         }
      }
   }

   @Override
   protected void idle() {
      this.ticks = -1;
      this.here = false;
   }

   public void forceNow() {
      this.ticks = 1;
   }
}
