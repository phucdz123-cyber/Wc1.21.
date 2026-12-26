package dev.hungg.client.chaos;

import dev.hungg.client.mixin.ButtonAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Button.OnPress;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class DeceptiveMenu extends ChaosCard {
   private PauseScreen watched;
   private int ticks;

   DeceptiveMenu() {
      super("deceptive_menu");
   }

   @Override
   protected void tick(Minecraft mc) {
      if (!(mc.gui.screen() instanceof PauseScreen pause)) {
         this.watched = null;
      } else {
         if (pause != this.watched) {
            this.watched = pause;
            this.ticks = 0;
         }

         if (++this.ticks % 60 == 0) {
            List<Button> buttons = new ArrayList<>();

            for (GuiEventListener child : pause.children()) {
               if (child instanceof Button b && !isOurs(b) && b.visible) {
                  buttons.add(b);
               }
            }

            if (buttons.size() >= 2) {
               ThreadLocalRandom random = ThreadLocalRandom.current();

               for (int pair = 0; pair < 2 && buttons.size() >= 2; pair++) {
                  Button a = buttons.remove(random.nextInt(buttons.size()));
                  Button b = buttons.remove(random.nextInt(buttons.size()));
                  swap(a, b);
               }
            }
         }
      }
   }

   @Override
   protected void idle() {
      this.watched = null;
   }

   private static boolean isOurs(AbstractWidget w) {
      return w.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals("wildcards.active.button");
   }

   private static DeceptiveMenu.Face faceOf(Button b) {
      return new DeceptiveMenu.Face(b.getMessage(), ((ButtonAccessor)b).wildcards$onPress(), b.active);
   }

   private static void show(Button b, DeceptiveMenu.Face face) {
      b.setMessage(face.message());
      ((ButtonAccessor)b).wildcards$setOnPress(face.press());
      b.active = face.active();
   }

   private static void swap(Button a, Button b) {
      DeceptiveMenu.Face fa = faceOf(a);
      DeceptiveMenu.Face fb = faceOf(b);
      show(a, fb);
      show(b, fa);
   }

   private record Face(Component message, OnPress press, boolean active) {
   }
}
