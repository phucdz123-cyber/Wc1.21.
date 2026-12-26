/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.core.BlockPos
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.FormattedText
 */
package dev.hungg.client.chaos;

import dev.hungg.client.chaos.ChaosCard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

public final class Gps
extends ChaosCard {
    Gps() {
        super("gps");
    }

    @Override
    protected boolean hasOverlay() {
        return true;
    }

    @Override
    protected void overlay(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        BlockPos pos = mc.player.blockPosition();
        Component biome = mc.level.getBiome(pos).unwrapKey().map(key -> Component.translatable((String)key.identifier().toLanguageKey("biome"))).orElse((Component)Component.literal((String)"?"));
        Component[] lines = new Component[]{Component.translatable((String)"wildcards.gps.coords", (Object[])new Object[]{pos.getX(), pos.getY(), pos.getZ()}), Component.translatable((String)"wildcards.gps.facing", (Object[])new Object[]{Component.translatable((String)("wildcards.gps.dir." + mc.player.getDirection().getName()))}), Component.translatable((String)"wildcards.gps.biome", (Object[])new Object[]{biome})};
        int width = 0;
        for (Component line : lines) {
            width = Math.max(width, mc.font.width((FormattedText)line));
        }
        g.fill(2, 2, width + 8, 6 + lines.length * 10, 0x60000000);
        for (int i = 0; i < lines.length; ++i) {
            g.text(mc.font, lines[i], 5, 5 + i * 10, -1, true);
        }
    }
}

