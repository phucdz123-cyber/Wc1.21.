/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.components.AbstractWidget
 *  net.minecraft.client.gui.components.Button
 *  net.minecraft.client.gui.components.Button$OnPress
 *  net.minecraft.client.gui.components.events.GuiEventListener
 *  net.minecraft.client.gui.screens.PauseScreen
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.ComponentContents
 *  net.minecraft.network.chat.contents.TranslatableContents
 */
package dev.hungg.client.chaos;

import dev.hungg.client.chaos.ChaosCard;
import dev.hungg.client.mixin.ButtonAccessor;
import java.util.ArrayList;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentContents;
import net.minecraft.network.chat.contents.TranslatableContents;

public final class DeceptiveMenu
extends ChaosCard {
    private PauseScreen watched;
    private int ticks;

    DeceptiveMenu() {
        super("deceptive_menu");
    }

    @Override
    protected void tick(Minecraft mc) {
        Screen screen = mc.gui.screen();
        if (!(screen instanceof PauseScreen)) {
            this.watched = null;
            return;
        }
        PauseScreen pause = (PauseScreen)screen;
        if (pause != this.watched) {
            this.watched = pause;
            this.ticks = 0;
        }
        if (++this.ticks % 60 != 0) {
            return;
        }
        ArrayList<Button> buttons = new ArrayList<Button>();
        for (GuiEventListener child : pause.children()) {
            Button b;
            if (!(child instanceof Button) || DeceptiveMenu.isOurs((AbstractWidget)(b = (Button)child)) || !b.visible) continue;
            buttons.add(b);
        }
        if (buttons.size() < 2) {
            return;
        }
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int pair = 0; pair < 2 && buttons.size() >= 2; ++pair) {
            Button a = (Button)buttons.remove(random.nextInt(buttons.size()));
            Button b = (Button)buttons.remove(random.nextInt(buttons.size()));
            DeceptiveMenu.swap(a, b);
        }
    }

    @Override
    protected void idle() {
        this.watched = null;
    }

    private static boolean isOurs(AbstractWidget w) {
        TranslatableContents t;
        ComponentContents componentContents = w.getMessage().getContents();
        return componentContents instanceof TranslatableContents && (t = (TranslatableContents)componentContents).getKey().equals("wildcards.active.button");
    }

    private static Face faceOf(Button b) {
        return new Face(b.getMessage(), ((ButtonAccessor)b).wildcards$onPress(), b.active);
    }

    private static void show(Button b, Face face) {
        b.setMessage(face.message());
        ((ButtonAccessor)b).wildcards$setOnPress(face.press());
        b.active = face.active();
    }

    private static void swap(Button a, Button b) {
        Face fa = DeceptiveMenu.faceOf(a);
        Face fb = DeceptiveMenu.faceOf(b);
        DeceptiveMenu.show(a, fb);
        DeceptiveMenu.show(b, fa);
    }

    private record Face(Component message, Button.OnPress press, boolean active) {
    }
}

