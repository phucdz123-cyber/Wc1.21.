/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.ChatFormatting
 *  net.minecraft.client.Minecraft
 *  net.minecraft.network.chat.Component
 *  net.minecraft.util.Util
 */
package dev.hungg.client.chaos;

import dev.hungg.client.chaos.ChaosCard;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

public final class NoF3
extends ChaosCard {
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
        if (now - lastMessage < 1000L || mc.gui == null) {
            return;
        }
        lastMessage = now;
        ++messages;
        mc.gui.chatListener().handleSystemMessage((Component)Component.translatable((String)"wildcards.no_f3.denied").withStyle(ChatFormatting.RED), false);
    }

    public static int messages() {
        return messages;
    }
}

