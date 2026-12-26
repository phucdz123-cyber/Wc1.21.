/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.network.RegistryFriendlyByteBuf
 *  net.minecraft.network.codec.StreamCodec
 *  net.minecraft.network.protocol.common.custom.CustomPacketPayload
 *  net.minecraft.network.protocol.common.custom.CustomPacketPayload$Type
 */
package dev.hungg.network;

import dev.hungg.Wildcards;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ChoosePayload(int pickIndex, int slot) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<ChoosePayload> TYPE = new CustomPacketPayload.Type(Wildcards.id("choose"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChoosePayload> CODEC = StreamCodec.of((buf, p) -> p.write((RegistryFriendlyByteBuf)buf), ChoosePayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(this.pickIndex);
        buf.writeVarInt(this.slot);
    }

    private static ChoosePayload read(RegistryFriendlyByteBuf buf) {
        return new ChoosePayload(buf.readVarInt(), buf.readVarInt());
    }

    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

