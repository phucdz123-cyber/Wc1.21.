/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.FriendlyByteBuf
 *  net.minecraft.network.RegistryFriendlyByteBuf
 *  net.minecraft.network.codec.StreamCodec
 *  net.minecraft.network.protocol.common.custom.CustomPacketPayload
 *  net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type
 */
package dev.hungg.network;

import dev.hungg.Wildcards;
import dev.hungg.network.CardView;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record PickStatePayload(boolean open, int pickIndex, String source, List<CardView> cards, int changedSlot, int rerolls, int queued) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<PickStatePayload> TYPE = new CustomPacketPayload.Type(Wildcards.id("pick_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PickStatePayload> CODEC = StreamCodec.of((buf, p) -> p.write((RegistryFriendlyByteBuf)buf), PickStatePayload::read);

    public PickStatePayload {
        cards = List.copyOf(cards);
    }

    public static PickStatePayload closed(int queued, int rerolls) {
        return new PickStatePayload(false, -1, "", List.of(), -1, rerolls, queued);
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(this.open);
        buf.writeVarInt(this.pickIndex);
        buf.writeUtf(this.source);
        buf.writeVarInt(this.cards.size());
        for (CardView c : this.cards) {
            c.write((FriendlyByteBuf)buf);
        }
        buf.writeVarInt(this.changedSlot + 1);
        buf.writeVarInt(this.rerolls);
        buf.writeVarInt(this.queued);
    }

    private static PickStatePayload read(RegistryFriendlyByteBuf buf) {
        boolean open = buf.readBoolean();
        int pickIndex = buf.readVarInt();
        String source = buf.readUtf();
        int n = buf.readVarInt();
        ArrayList<CardView> cards = new ArrayList<CardView>(Math.min(n, 8));
        for (int i = 0; i < n; ++i) {
            cards.add(CardView.read((FriendlyByteBuf)buf));
        }
        return new PickStatePayload(open, pickIndex, source, cards, buf.readVarInt() - 1, buf.readVarInt(), buf.readVarInt());
    }

    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

