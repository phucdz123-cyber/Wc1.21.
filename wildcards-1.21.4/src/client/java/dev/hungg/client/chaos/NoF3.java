package dev.hungg.client.chaos;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

public final class NoF3 extends ChaosCard {
   private static final long MESSAGE_GAP_MS = 1000L;
   private static long lastMessage = -1000L;
   private static int messages;

   NoF3() {
      super("no_f3");
   }

   @Override
   protected void tick(Minecraft mc) {
      if (mc.debugEntries.isOverlayVisible()) {
         mc.debugEntries.setOverlayVisible(false);
      }
   }

   public static void denied() {
      long now = Util.getMillis();
      Minecraft mc = Minecraft.getInstance();
      if (now - lastMessage >= 1000L && mc.gui != null) {
         lastMessage = now;
         messages++;
         mc.gui.chatListener().handleSystemMessage(Component.translatable("wildcards.no_f3.denied").withStyle(ChatFormatting.RED), false);
      }
   }

   public static int messages() {
      return messages;
   }
}
