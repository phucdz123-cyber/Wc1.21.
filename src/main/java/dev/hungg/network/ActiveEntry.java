/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.FriendlyByteBuf
 */
package dev.hungg.network;

import dev.hungg.core.Rarity;
import dev.hungg.network.CardView;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

public record ActiveEntry(int kind, String id, boolean debuff, Rarity rarity, int stacks, List<String> args, List<String> categories, boolean scaling, long counter) {
    public static final int MODIFIER = 0;
    public static final int COMBO_BUFF = 1;
    public static final int COMBO_DEBUFF = 2;

    public ActiveEntry {
        args = List.copyOf(args);
        categories = List.copyOf(categories);
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.kind);
        buf.writeUtf(this.id);
        buf.writeBoolean(this.debuff);
        buf.writeEnum((Enum)this.rarity);
        buf.writeVarInt(this.stacks);
        CardView.writeStrings(buf, this.args);
        CardView.writeStrings(buf, this.categories);
        buf.writeBoolean(this.scaling);
        buf.writeVarLong(this.counter);
    }

    public static ActiveEntry read(FriendlyByteBuf buf) {
        return new ActiveEntry(buf.readVarInt(), buf.readUtf(), buf.readBoolean(), (Rarity)buf.readEnum(Rarity.class), buf.readVarInt(), CardView.readStrings(buf), CardView.readStrings(buf), buf.readBoolean(), buf.readVarLong());
    }
}

