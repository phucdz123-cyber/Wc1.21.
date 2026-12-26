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
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RevealPayload(int pickIndex, int slot, CardView card) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<RevealPayload> TYPE = new CustomPacketPayload.Type(Wildcards.id("reveal"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RevealPayload> CODEC = StreamCodec.of((buf, p) -> p.write((RegistryFriendlyByteBuf)buf), RevealPayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(this.pickIndex);
        buf.writeVarInt(this.slot);
        this.card.write((FriendlyByteBuf)buf);
    }

    private static RevealPayload read(RegistryFriendlyByteBuf buf) {
        return new RevealPayload(buf.readVarInt(), buf.readVarInt(), CardView.read((FriendlyByteBuf)buf));
    }

    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

