/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.ChatFormatting
 *  net.minecraft.client.gui.Font
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.FormattedText
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.util.FormattedCharSequence
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 */
package dev.hungg.client.ui;

import dev.hungg.client.ui.CategoryIcons;
import dev.hungg.core.Rarity;
import dev.hungg.data.LangKeys;
import dev.hungg.network.CardView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

public final class CardArt {
    public static final int W = 100;
    public static final int H = 156;
    private static final int BODY = -15263971;
    private static final int TEXT = -1644818;
    private static final int DIM = -5723976;
    private static final int BUFF = -9641862;
    private static final int DEBUFF = -38037;
    private static boolean truncated;

    private CardArt() {
    }

    public static int color(Rarity rarity) {
        return switch (rarity) {
            default -> throw new MatchException(null, null);
            case Rarity.COMMON -> -4934466;
            case Rarity.UNCOMMON -> -11151782;
            case Rarity.RARE -> -11559937;
            case Rarity.EPIC -> -4956929;
            case Rarity.LEGENDARY -> -19424;
        };
    }

    private static int alpha(int argb, int a) {
        return a << 24 | argb & 0xFFFFFF;
    }

    public static void roundFill(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
        g.fill(x0 + 2, y0, x1 - 2, y1, color);
        g.fill(x0, y0 + 2, x1, y1 - 2, color);
        g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, color);
    }

    private static int text(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int maxWidth, float scale, int color, int maxLines) {
        List lines = font.split((FormattedText)text, (int)((float)maxWidth / scale));
        int lineHeight = Math.round(9.0f * scale) + 1;
        int shown = Math.min(lines.size(), maxLines);
        for (int i = 0; i < shown; ++i) {
            g.pose().pushMatrix();
            g.pose().translate((float)x, (float)(y + i * lineHeight));
            g.pose().scale(scale, scale);
            g.text(font, (FormattedCharSequence)lines.get(i), 0, 0, color, false);
            g.pose().popMatrix();
        }
        return y + shown * lineHeight;
    }

    private static int fitName(GuiGraphicsExtractor g, Font font, Component name, int x, int y, int maxWidth, float startScale, int color) {
        for (float scale = startScale; scale >= 0.6f; scale -= 0.05f) {
            if (font.split((FormattedText)name, (int)((float)maxWidth / scale)).size() > 2) continue;
            return CardArt.text(g, font, name, x, y, maxWidth, scale, color, 2);
        }
        if (font.split((FormattedText)name, (int)((float)maxWidth / 0.6f)).size() > 3) {
            truncated = true;
        }
        return CardArt.text(g, font, name, x, y, maxWidth, 0.6f, color, 3);
    }

    public static boolean consumeTruncated() {
        boolean t = truncated;
        truncated = false;
        return t;
    }

    private static void fitText(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int maxWidth, float startScale, int color, int height) {
        float scale;
        for (scale = startScale; scale >= 0.56f; scale -= 0.04f) {
            List lines = font.split((FormattedText)text, (int)((float)maxWidth / scale));
            int lineHeight = Math.round(9.0f * scale) + 1;
            if (lines.size() * lineHeight > height) continue;
            CardArt.text(g, font, text, x, y, maxWidth, scale, color, lines.size());
            return;
        }
        scale = 0.56f;
        int lineHeight = Math.round(9.0f * scale) + 1;
        int fit = Math.max(1, height / lineHeight);
        List lines = font.split((FormattedText)text, (int)((float)maxWidth / scale));
        truncated = true;
        for (int i = 0; i < fit && i < lines.size(); ++i) {
            g.pose().pushMatrix();
            g.pose().translate((float)x, (float)(y + i * lineHeight));
            g.pose().scale(scale, scale);
            g.text(font, (FormattedCharSequence)lines.get(i), 0, 0, color, false);
            if (i == fit - 1) {
                g.text(font, (Component)Component.literal((String)"..."), font.width((FormattedCharSequence)lines.get(i)) + 1, 0, color, false);
            }
            g.pose().popMatrix();
        }
    }

    public static List<Component> fullText(CardView view) {
        ArrayList<Component> out = new ArrayList<Component>();
        if (view.isCombo()) {
            out.add((Component)Component.translatable((String)LangKeys.legendaryName(view.comboId())).withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.GOLD}));
            out.add((Component)Component.translatable((String)LangKeys.legendaryBuff(view.comboId()), (Object[])view.buffArgs().toArray()).withStyle(ChatFormatting.GREEN));
            out.add((Component)Component.translatable((String)LangKeys.legendaryDebuff(view.comboId()), (Object[])view.debuffArgs().toArray()).withStyle(ChatFormatting.RED));
            return out;
        }
        out.add((Component)Component.translatable((String)LangKeys.modifierName(view.buffId())).withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.GREEN}));
        out.add((Component)Component.translatable((String)LangKeys.modifierDescription(view.buffId()), (Object[])view.buffArgs().toArray()));
        if (!view.hidden()) {
            out.add((Component)Component.translatable((String)LangKeys.modifierName(view.debuffId())).withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.RED}));
            out.add((Component)Component.translatable((String)LangKeys.modifierDescription(view.debuffId()), (Object[])view.debuffArgs().toArray()));
        }
        return out;
    }

    public static void drawBack(GuiGraphicsExtractor g, Font font) {
        CardArt.roundFill(g, 0, 0, 100, 156, -8692776);
        CardArt.roundFill(g, 2, 2, 98, 154, -14937040);
        for (int x = 10; x < 92; x += 12) {
            for (int y = 10; y < 148; y += 12) {
                g.fill(x, y, x + 2, y + 2, 1434147800);
            }
        }
        g.outline(8, 8, 84, 140, -2005181480);
        g.pose().pushMatrix();
        g.pose().translate(50.0f, 64.0f);
        g.pose().scale(3.0f, 3.0f);
        g.centeredText(font, (Component)Component.literal((String)"?").withStyle(ChatFormatting.BOLD), 0, 0, -4743937);
        g.pose().popMatrix();
    }

    public static void drawFace(GuiGraphicsExtractor g, Font font, CardView view, long timeMs) {
        int rc = CardArt.color(view.rarity());
        CardArt.roundFill(g, 0, 0, 100, 156, rc);
        CardArt.roundFill(g, 2, 2, 98, 154, -15263971);
        g.fillGradient(2, 2, 98, 22, CardArt.alpha(rc, 128), CardArt.alpha(rc, 0));
        MutableComponent rarityName = Component.translatable((String)("wildcards.rarity." + view.rarity().name().toLowerCase())).withStyle(ChatFormatting.BOLD);
        g.centeredText(font, (Component)rarityName, 50, 6, rc);
        if (view.isCombo()) {
            CardArt.drawCombo(g, font, view, rc);
        } else {
            CardArt.drawSection(g, font, 22, 82, true, (Component)Component.translatable((String)LangKeys.modifierName(view.buffId())), (Component)Component.translatable((String)LangKeys.modifierDescription(view.buffId()), (Object[])view.buffArgs().toArray()), view.buffCategories(), false);
            g.fill(8, 84, 92, 85, 0x44FFFFFF);
            if (view.hidden()) {
                CardArt.drawHidden(g, font);
            } else {
                CardArt.drawSection(g, font, 88, 152, false, (Component)Component.translatable((String)LangKeys.modifierName(view.debuffId())), (Component)Component.translatable((String)LangKeys.modifierDescription(view.debuffId()), (Object[])view.debuffArgs().toArray()), view.debuffCategories(), false);
            }
        }
        if (view.rarity() == Rarity.LEGENDARY) {
            CardArt.glint(g, timeMs);
        } else if (view.rarity() == Rarity.EPIC) {
            g.outline(0, 0, 100, 156, CardArt.alpha(rc, 48 + (int)(48.0 * (0.5 + 0.5 * Math.sin((double)timeMs / 400.0)))));
        }
    }

    private static void drawSection(GuiGraphicsExtractor g, Font font, int top, int bottom, boolean buff, Component name, Component desc, List<String> categories, boolean combo) {
        int tone = buff ? -9641862 : -38037;
        MutableComponent tag = Component.translatable((String)(buff ? "wildcards.card.buff" : "wildcards.card.debuff")).withStyle(ChatFormatting.BOLD);
        CardArt.text(g, font, (Component)tag, 7, top + 1, 100, 0.7f, tone, 1);
        int iconX = 92;
        for (String category : categories) {
            g.pose().pushMatrix();
            g.pose().translate((float)(iconX -= 11), (float)(top - 1));
            g.pose().scale(0.65f, 0.65f);
            g.item(CategoryIcons.of(category), 0, 0);
            g.pose().popMatrix();
        }
        int y = CardArt.fitName(g, font, (Component)name.copy().withStyle(ChatFormatting.BOLD), 7, top + 10, 86, 0.9f, tone);
        CardArt.fitText(g, font, desc, 7, y + 2, 86, combo ? 0.72f : 0.78f, -1644818, bottom - (y + 2));
    }

    private static void drawHidden(GuiGraphicsExtractor g, Font font) {
        CardArt.text(g, font, (Component)Component.translatable((String)"wildcards.card.debuff").withStyle(ChatFormatting.BOLD), 7, 89, 100, 0.7f, -38037, 1);
        g.pose().pushMatrix();
        g.pose().translate(50.0f, 108.0f);
        g.pose().scale(2.2f, 2.2f);
        g.centeredText(font, (Component)Component.translatable((String)"wildcards.hidden_debuff").withStyle(ChatFormatting.BOLD), 0, 0, -38037);
        g.pose().popMatrix();
        CardArt.text(g, font, (Component)Component.translatable((String)"wildcards.card.hidden_note"), 7, 132, 86, 0.72f, -5723976, 2);
    }

    private static void drawCombo(GuiGraphicsExtractor g, Font font, CardView view, int rc) {
        g.pose().pushMatrix();
        g.pose().translate(42.0f, 17.0f);
        g.item(new ItemStack((ItemLike)Items.NETHER_STAR), 0, 0);
        g.pose().popMatrix();
        MutableComponent name = Component.translatable((String)LangKeys.legendaryName(view.comboId())).withStyle(ChatFormatting.BOLD);
        int y = CardArt.fitName(g, font, (Component)name, 6, 36, 88, 0.95f, rc);
        int top = Math.max(y + 3, 54);
        CardArt.drawSection(g, font, top, 100, true, (Component)Component.empty(), (Component)Component.translatable((String)LangKeys.legendaryBuff(view.comboId()), (Object[])view.buffArgs().toArray()), List.of(), true);
        g.fill(8, 101, 92, 102, 0x44FFFFFF);
        CardArt.drawSection(g, font, 104, 152, false, (Component)Component.empty(), (Component)Component.translatable((String)LangKeys.legendaryDebuff(view.comboId()), (Object[])view.debuffArgs().toArray()), List.of(), true);
    }

    private static void glint(GuiGraphicsExtractor g, long timeMs) {
        double phase = (double)timeMs * 0.09 % 296.0;
        for (int y = 2; y < 154; y += 2) {
            int x = (int)(phase - (double)y);
            int x0 = Math.max(3, x);
            int x1 = Math.min(97, x + 12);
            if (x1 <= x0) continue;
            g.fill(x0, y, x1, y + 2, 822077104);
        }
        int pulse = 64 + (int)(64.0 * (0.5 + 0.5 * Math.sin((double)timeMs / 250.0)));
        g.outline(-1, -1, 102, 158, CardArt.alpha(16757792, pulse));
    }
}

