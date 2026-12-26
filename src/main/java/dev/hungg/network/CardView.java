/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.FriendlyByteBuf
 */
package dev.hungg.network;

import dev.hungg.core.Rarity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record CardView(Rarity rarity, String comboId, String buffId, String debuffId, boolean hidden, List<String> buffArgs, List<String> debuffArgs, List<String> buffCategories, List<String> debuffCategories) {
    public CardView {
        buffArgs = List.copyOf(buffArgs);
        debuffArgs = List.copyOf(debuffArgs);
        buffCategories = List.copyOf(buffCategories);
        debuffCategories = List.copyOf(debuffCategories);
    }

    public boolean isCombo() {
        return !this.comboId.isEmpty();
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeEnum((Enum)this.rarity);
        buf.writeUtf(this.comboId);
        buf.writeUtf(this.buffId);
        buf.writeUtf(this.debuffId);
        buf.writeBoolean(this.hidden);
        CardView.writeStrings(buf, this.buffArgs);
        CardView.writeStrings(buf, this.debuffArgs);
        CardView.writeStrings(buf, this.buffCategories);
        CardView.writeStrings(buf, this.debuffCategories);
    }

    public static CardView read(FriendlyByteBuf buf) {
        return new CardView((Rarity)buf.readEnum(Rarity.class), buf.readUtf(), buf.readUtf(), buf.readUtf(), buf.readBoolean(), CardView.readStrings(buf), CardView.readStrings(buf), CardView.readStrings(buf), CardView.readStrings(buf));
    }

    static void writeStrings(FriendlyByteBuf buf, List<String> list) {
        buf.writeVarInt(list.size());
        for (String s : list) {
            buf.writeUtf(s);
        }
    }

    static List<String> readStrings(FriendlyByteBuf buf) {
        int n = buf.readVarInt();
        ArrayList<String> out = new ArrayList<String>(Math.min(n, 64));
        for (int i = 0; i < n; ++i) {
            out.add(buf.readUtf());
        }
        return out;
    }
}

