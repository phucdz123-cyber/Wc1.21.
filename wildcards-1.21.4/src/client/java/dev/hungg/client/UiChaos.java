package dev.hungg.client;

import dev.hungg.client.ui.ActiveCardsScreen;
import dev.hungg.client.ui.PickScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.FontDescription.Resource;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

public final class UiChaos {
   public static final FontDescription GALACTIC = new Resource(Identifier.withDefaultNamespace("alt"));

   private UiChaos() {
   }

   public static boolean active(String name) {
      return ClientRun.has("wildcards:" + name);
   }

   public static boolean exempt(Screen screen) {
      return screen instanceof PickScreen || screen instanceof ActiveCardsScreen;
   }

   public static boolean exempt() {
      Minecraft mc = Minecraft.getInstance();
      return mc.gui != null && exempt(mc.gui.screen());
   }

   public static double seconds() {
      return Util.getMillis() / 1000.0;
   }
}
