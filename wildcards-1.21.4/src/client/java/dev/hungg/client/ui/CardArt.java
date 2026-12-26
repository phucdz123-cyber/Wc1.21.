package dev.hungg.client.ui;

import dev.hungg.core.Rarity;
import dev.hungg.data.LangKeys;
import dev.hungg.network.CardView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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
         case COMMON -> -4934466;
         case UNCOMMON -> -11151782;
         case RARE -> -11559937;
         case EPIC -> -4956929;
         case LEGENDARY -> -19424;
      };
   }

   private static int alpha(int argb, int a) {
      return a << 24 | argb & 16777215;
   }

   public static void roundFill(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color) {
      g.fill(x0 + 2, y0, x1 - 2, y1, color);
      g.fill(x0, y0 + 2, x1, y1 - 2, color);
      g.fill(x0 + 1, y0 + 1, x1 - 1, y1 - 1, color);
   }

   private static int text(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int maxWidth, float scale, int color, int maxLines) {
      List<FormattedCharSequence> lines = font.split(text, (int)(maxWidth / scale));
      int lineHeight = Math.round(9.0F * scale) + 1;
      int shown = Math.min(lines.size(), maxLines);

      for (int i = 0; i < shown; i++) {
         g.pose().pushMatrix();
         g.pose().translate(x, y + i * lineHeight);
         g.pose().scale(scale, scale);
         g.text(font, lines.get(i), 0, 0, color, false);
         g.pose().popMatrix();
      }

      return y + shown * lineHeight;
   }

   private static int fitName(GuiGraphicsExtractor g, Font font, Component name, int x, int y, int maxWidth, float startScale, int color) {
      for (float scale = startScale; scale >= 0.6F; scale -= 0.05F) {
         if (font.split(name, (int)(maxWidth / scale)).size() <= 2) {
            return text(g, font, name, x, y, maxWidth, scale, color, 2);
         }
      }

      if (font.split(name, (int)(maxWidth / 0.6F)).size() > 3) {
         truncated = true;
      }

      return text(g, font, name, x, y, maxWidth, 0.6F, color, 3);
   }

   public static boolean consumeTruncated() {
      boolean t = truncated;
      truncated = false;
      return t;
   }

   private static void fitText(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int maxWidth, float startScale, int color, int height) {
      for (float scale = startScale; scale >= 0.56F; scale -= 0.04F) {
         List<FormattedCharSequence> lines = font.split(text, (int)(maxWidth / scale));
         int lineHeight = Math.round(9.0F * scale) + 1;
         if (lines.size() * lineHeight <= height) {
            text(g, font, text, x, y, maxWidth, scale, color, lines.size());
            return;
         }
      }

      float scale = 0.56F;
      int lineHeight = Math.round(9.0F * scale) + 1;
      int fit = Math.max(1, height / lineHeight);
      List<FormattedCharSequence> lines = font.split(text, (int)(maxWidth / scale));
      truncated = true;

      for (int i = 0; i < fit && i < lines.size(); i++) {
         g.pose().pushMatrix();
         g.pose().translate(x, y + i * lineHeight);
         g.pose().scale(scale, scale);
         g.text(font, lines.get(i), 0, 0, color, false);
         if (i == fit - 1) {
            g.text(font, Component.literal("..."), font.width(lines.get(i)) + 1, 0, color, false);
         }

         g.pose().popMatrix();
      }
   }

   public static List<Component> fullText(CardView view) {
      List<Component> out = new ArrayList<>();
      if (view.isCombo()) {
         out.add(Component.translatable(LangKeys.legendaryName(view.comboId())).withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.GOLD}));
         out.add(Component.translatable(LangKeys.legendaryBuff(view.comboId()), view.buffArgs().toArray()).withStyle(ChatFormatting.GREEN));
         out.add(Component.translatable(LangKeys.legendaryDebuff(view.comboId()), view.debuffArgs().toArray()).withStyle(ChatFormatting.RED));
         return out;
      }

      out.add(Component.translatable(LangKeys.modifierName(view.buffId())).withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.GREEN}));
      out.add(Component.translatable(LangKeys.modifierDescription(view.buffId()), view.buffArgs().toArray()));
      if (!view.hidden()) {
         out.add(Component.translatable(LangKeys.modifierName(view.debuffId())).withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.RED}));
         out.add(Component.translatable(LangKeys.modifierDescription(view.debuffId()), view.debuffArgs().toArray()));
      }

      return out;
   }

   public static void drawBack(GuiGraphicsExtractor g, Font font) {
      roundFill(g, 0, 0, 100, 156, -8692776);
      roundFill(g, 2, 2, 98, 154, -14937040);

      for (int x = 10; x < 92; x += 12) {
         for (int y = 10; y < 148; y += 12) {
            g.fill(x, y, x + 2, y + 2, 1434147800);
         }
      }

      g.outline(8, 8, 84, 140, -2005181480);
      g.pose().pushMatrix();
      g.pose().translate(50.0F, 64.0F);
      g.pose().scale(3.0F, 3.0F);
      g.centeredText(font, Component.literal("?").withStyle(ChatFormatting.BOLD), 0, 0, -4743937);
      g.pose().popMatrix();
   }

   public static void drawFace(GuiGraphicsExtractor g, Font font, CardView view, long timeMs) {
      int rc = color(view.rarity());
      roundFill(g, 0, 0, 100, 156, rc);
      roundFill(g, 2, 2, 98, 154, -15263971);
      g.fillGradient(2, 2, 98, 22, alpha(rc, 128), alpha(rc, 0));
      Component rarityName = Component.translatable("wildcards.rarity." + view.rarity().name().toLowerCase()).withStyle(ChatFormatting.BOLD);
      g.centeredText(font, rarityName, 50, 6, rc);
      if (view.isCombo()) {
         drawCombo(g, font, view, rc);
      } else {
         drawSection(
            g,
            font,
            22,
            82,
            true,
            Component.translatable(LangKeys.modifierName(view.buffId())),
            Component.translatable(LangKeys.modifierDescription(view.buffId()), view.buffArgs().toArray()),
            view.buffCategories(),
            false
         );
         g.fill(8, 84, 92, 85, 1157627903);
         if (view.hidden()) {
            drawHidden(g, font);
         } else {
            drawSection(
               g,
               font,
               88,
               152,
               false,
               Component.translatable(LangKeys.modifierName(view.debuffId())),
               Component.translatable(LangKeys.modifierDescription(view.debuffId()), view.debuffArgs().toArray()),
               view.debuffCategories(),
               false
            );
         }
      }

      if (view.rarity() == Rarity.LEGENDARY) {
         glint(g, timeMs);
      } else if (view.rarity() == Rarity.EPIC) {
         g.outline(0, 0, 100, 156, alpha(rc, 48 + (int)(48.0 * (0.5 + 0.5 * Math.sin(timeMs / 400.0)))));
      }
   }

   private static void drawSection(
      GuiGraphicsExtractor g, Font font, int top, int bottom, boolean buff, Component name, Component desc, List<String> categories, boolean combo
   ) {
      int tone = buff ? -9641862 : -38037;
      Component tag = Component.translatable(buff ? "wildcards.card.buff" : "wildcards.card.debuff").withStyle(ChatFormatting.BOLD);
      text(g, font, tag, 7, top + 1, 100, 0.7F, tone, 1);
      int iconX = 92;

      for (String category : categories) {
         iconX -= 11;
         g.pose().pushMatrix();
         g.pose().translate(iconX, top - 1);
         g.pose().scale(0.65F, 0.65F);
         g.item(CategoryIcons.of(category), 0, 0);
         g.pose().popMatrix();
      }

      int y = fitName(g, font, name.copy().withStyle(ChatFormatting.BOLD), 7, top + 10, 86, 0.9F, tone);
      fitText(g, font, desc, 7, y + 2, 86, combo ? 0.72F : 0.78F, -1644818, bottom - (y + 2));
   }

   private static void drawHidden(GuiGraphicsExtractor g, Font font) {
      text(g, font, Component.translatable("wildcards.card.debuff").withStyle(ChatFormatting.BOLD), 7, 89, 100, 0.7F, -38037, 1);
      g.pose().pushMatrix();
      g.pose().translate(50.0F, 108.0F);
      g.pose().scale(2.2F, 2.2F);
      g.centeredText(font, Component.translatable("wildcards.hidden_debuff").withStyle(ChatFormatting.BOLD), 0, 0, -38037);
      g.pose().popMatrix();
      text(g, font, Component.translatable("wildcards.card.hidden_note"), 7, 132, 86, 0.72F, -5723976, 2);
   }

   private static void drawCombo(GuiGraphicsExtractor g, Font font, CardView view, int rc) {
      g.pose().pushMatrix();
      g.pose().translate(42.0F, 17.0F);
      g.item(new ItemStack(Items.NETHER_STAR), 0, 0);
      g.pose().popMatrix();
      MutableComponent name = Component.translatable(LangKeys.legendaryName(view.comboId())).withStyle(ChatFormatting.BOLD);
      int y = fitName(g, font, name, 6, 36, 88, 0.95F, rc);
      int top = Math.max(y + 3, 54);
      drawSection(
         g, font, top, 100, true, Component.empty(), Component.translatable(LangKeys.legendaryBuff(view.comboId()), view.buffArgs().toArray()), List.of(), true
      );
      g.fill(8, 101, 92, 102, 1157627903);
      drawSection(
         g,
         font,
         104,
         152,
         false,
         Component.empty(),
         Component.translatable(LangKeys.legendaryDebuff(view.comboId()), view.debuffArgs().toArray()),
         List.of(),
         true
      );
   }

   private static void glint(GuiGraphicsExtractor g, long timeMs) {
      double phase = timeMs * 0.09 % 296.0;

      for (int y = 2; y < 154; y += 2) {
         int x = (int)(phase - y);
         int x0 = Math.max(3, x);
         int x1 = Math.min(97, x + 12);
         if (x1 > x0) {
            g.fill(x0, y, x1, y + 2, 822077104);
         }
      }

      int pulse = 64 + (int)(64.0 * (0.5 + 0.5 * Math.sin(timeMs / 250.0)));
      g.outline(-1, -1, 102, 158, alpha(16757792, pulse));
   }
}
