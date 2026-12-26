package dev.hungg.network;

import dev.hungg.core.Card;
import dev.hungg.data.LangKeys;
import dev.hungg.data.LegendaryCombo;
import dev.hungg.data.WildcardsData;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.HoverEvent.ShowText;

public final class PickText {
   public static final int LEGENDARY_ORANGE = 16757792;

   private PickText() {
   }

   public static Component describe(Card card) {
      CardView view = Views.card(card, WildcardsData.content());
      if (card.isCombo()) {
         LegendaryCombo combo = WildcardsData.content().combo(card.comboId()).orElse(null);
         Component buff = Component.translatable(LangKeys.legendaryBuff(card.comboId()), view.buffArgs().toArray()).withStyle(ChatFormatting.GREEN);
         Component debuff = Component.translatable(LangKeys.legendaryDebuff(card.comboId()), view.debuffArgs().toArray()).withStyle(ChatFormatting.RED);
         Component both = Component.empty().append(buff).append("\n").append(debuff);
         return Component.translatable(combo != null ? combo.nameKey() : LangKeys.legendaryName(card.comboId()))
            .withStyle(Style.EMPTY.withColor(16757792).withHoverEvent(new ShowText(both)));
      } else {
         MutableComponent out = name(LangKeys.modifierName(card.buffId()), LangKeys.modifierDescription(card.buffId()), view.buffArgs(), ChatFormatting.GREEN);
         out.append(Component.literal(" / ").withStyle(ChatFormatting.GRAY));
         out.append(
            card.hidden()
               ? Component.translatable("wildcards.hidden_debuff").withStyle(ChatFormatting.RED)
               : name(LangKeys.modifierName(card.debuffId()), LangKeys.modifierDescription(card.debuffId()), view.debuffArgs(), ChatFormatting.RED)
         );
         return out;
      }
   }

   public static Component actionMessage(Component player, String action) {
      Component who = player.copy().withStyle(ChatFormatting.GREEN);
      Component what = Component.translatableWithFallback("wildcards.action." + action, action).withStyle(ChatFormatting.AQUA);
      return Component.translatable("wildcards.action.got", new Object[]{who, what});
   }

   private static MutableComponent name(String nameKey, String descKey, List<String> args, ChatFormatting color) {
      Component desc = Component.translatable(descKey, args.toArray());
      return Component.translatable(nameKey).withStyle(Style.EMPTY.withColor(color).withHoverEvent(new ShowText(desc)));
   }
}
