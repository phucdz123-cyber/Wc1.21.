/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.client.screen.v1.ScreenEvents
 *  net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents
 *  net.fabricmc.fabric.api.client.screen.v1.Screens
 *  net.minecraft.client.gui.components.EditBox
 *  net.minecraft.client.gui.components.events.GuiEventListener
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.client.gui.screens.worldselection.CreateWorldScreen
 *  net.minecraft.network.chat.Component
 */
package dev.hungg.client;

import dev.hungg.state.PendingSeed;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;

public final class WorldSeedField {
    private static Screen lastScreen;

    private WorldSeedField() {
    }

    public static void register() {
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof CreateWorldScreen)) {
                return;
            }
            CreateWorldScreen create = (CreateWorldScreen)screen;
            if (screen != lastScreen) {
                lastScreen = screen;
                PendingSeed.clear();
            }
            EditBox box = new EditBox(client.font, 8, height - 62, 170, 20, (Component)Component.translatable((String)"wildcards.seed.field"));
            box.setHint((Component)Component.translatable((String)"wildcards.seed.field"));
            box.setMaxLength(40);
            box.setValue(PendingSeed.text());
            box.setResponder(text -> PendingSeed.set(text, () -> create.getUiState().getTargetFolder()));
            Screens.getWidgets((Screen)screen).add(box);
            ScreenMouseEvents.allowMouseClick((Screen)screen).register((s, event) -> {
                if (!box.isMouseOver(event.x(), event.y())) {
                    return true;
                }
                box.mouseClicked(event, false);
                s.setFocused((GuiEventListener)box);
                return false;
            });
        });
    }
}

