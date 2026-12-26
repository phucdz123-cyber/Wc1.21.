package dev.hungg.client;

import dev.hungg.state.PendingSeed;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AfterInit;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents.AllowMouseClick;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;

public final class WorldSeedField {
   private static Screen lastScreen;

   private WorldSeedField() {
   }

   public static void register() {
      ScreenEvents.AFTER_INIT.register((AfterInit)(client, screen, width, height) -> {
         if (screen instanceof CreateWorldScreen create) {
            if (screen != lastScreen) {
               lastScreen = screen;
               PendingSeed.clear();
            }

            EditBox box = new EditBox(client.font, 8, height - 62, 170, 20, Component.translatable("wildcards.seed.field"));
            box.setHint(Component.translatable("wildcards.seed.field"));
            box.setMaxLength(40);
            box.setValue(PendingSeed.text());
            box.setResponder(text -> PendingSeed.set(text, () -> create.getUiState().getTargetFolder()));
            Screens.getWidgets(screen).add(box);
            ScreenMouseEvents.allowMouseClick(screen).register((AllowMouseClick)(s, event) -> {
               if (!box.isMouseOver(event.x(), event.y())) {
                  return true;
               }

               box.mouseClicked(event, false);
               s.setFocused(box);
               return false;
            });
         }
      });
   }
}
