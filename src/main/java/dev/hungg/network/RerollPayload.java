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

public record RerollPayload(int pickIndex, int slot) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<RerollPayload> TYPE = new CustomPacketPayload.Type(Wildcards.id("reroll"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RerollPayload> CODEC = StreamCodec.of((buf, p) -> p.write((RegistryFriendlyByteBuf)buf), RerollPayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(this.pickIndex);
        buf.writeVarInt(this.slot);
    }

    private static RerollPayload read(RegistryFriendlyByteBuf buf) {
        return new RerollPayload(buf.readVarInt(), buf.readVarInt());
    }

    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

