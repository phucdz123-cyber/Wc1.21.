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

public record ScreenStatePayload(boolean blocked) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<ScreenStatePayload> TYPE = new CustomPacketPayload.Type(Wildcards.id("screen_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ScreenStatePayload> CODEC = StreamCodec.of((buf, p) -> p.write((RegistryFriendlyByteBuf)buf), ScreenStatePayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(this.blocked);
    }

    private static ScreenStatePayload read(RegistryFriendlyByteBuf buf) {
        return new ScreenStatePayload(buf.readBoolean());
    }

    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

