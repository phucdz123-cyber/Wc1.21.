/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.ChatFormatting
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.HoverEvent
 *  net.minecraft.network.chat.HoverEvent$ShowText
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.network.chat.Style
 */
package dev.hungg.network;

import dev.hungg.core.Card;
import dev.hungg.data.LangKeys;
import dev.hungg.data.LegendaryCombo;
import dev.hungg.data.WildcardsData;
import dev.hungg.network.CardView;
import dev.hungg.network.Views;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

public final class PickText {
    public static final int LEGENDARY_ORANGE = 16757792;

    private PickText() {
    }

    public static Component describe(Card card) {
        CardView view = Views.card(card, WildcardsData.content());
        if (card.isCombo()) {
            LegendaryCombo combo = WildcardsData.content().combo(card.comboId()).orElse(null);
            MutableComponent buff = Component.translatable((String)LangKeys.legendaryBuff(card.comboId()), (Object[])view.buffArgs().toArray()).withStyle(ChatFormatting.GREEN);
            MutableComponent debuff = Component.translatable((String)LangKeys.legendaryDebuff(card.comboId()), (Object[])view.debuffArgs().toArray()).withStyle(ChatFormatting.RED);
            MutableComponent both = Component.empty().append((Component)buff).append("\n").append((Component)debuff);
            return Component.translatable((String)(combo != null ? combo.nameKey() : LangKeys.legendaryName(card.comboId()))).withStyle(Style.EMPTY.withColor(16757792).withHoverEvent((HoverEvent)new HoverEvent.ShowText((Component)both)));
        }
        MutableComponent out = PickText.name(LangKeys.modifierName(card.buffId()), LangKeys.modifierDescription(card.buffId()), view.buffArgs(), ChatFormatting.GREEN);
        out.append((Component)Component.literal((String)" / ").withStyle(ChatFormatting.GRAY));
        out.append((Component)(card.hidden() ? Component.translatable((String)"wildcards.hidden_debuff").withStyle(ChatFormatting.RED) : PickText.name(LangKeys.modifierName(card.debuffId()), LangKeys.modifierDescription(card.debuffId()), view.debuffArgs(), ChatFormatting.RED)));
        return out;
    }

    public static Component actionMessage(Component player, String action) {
        MutableComponent who = player.copy().withStyle(ChatFormatting.GREEN);
        MutableComponent what = Component.translatableWithFallback((String)("wildcards.action." + action), (String)action).withStyle(ChatFormatting.AQUA);
        return Component.translatable((String)"wildcards.action.got", (Object[])new Object[]{who, what});
    }

    private static MutableComponent name(String nameKey, String descKey, List<String> args, ChatFormatting color) {
        MutableComponent desc = Component.translatable((String)descKey, (Object[])args.toArray());
        return Component.translatable((String)nameKey).withStyle(Style.EMPTY.withColor(color).withHoverEvent((HoverEvent)new HoverEvent.ShowText((Component)desc)));
    }
}

