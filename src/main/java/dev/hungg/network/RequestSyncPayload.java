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

public record RequestSyncPayload() implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<RequestSyncPayload> TYPE = new CustomPacketPayload.Type(Wildcards.id("request_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RequestSyncPayload> CODEC = StreamCodec.of((buf, p) -> p.write((RegistryFriendlyByteBuf)buf), RequestSyncPayload::read);

    private void write(RegistryFriendlyByteBuf buf) {
    }

    private static RequestSyncPayload read(RegistryFriendlyByteBuf buf) {
        return new RequestSyncPayload();
    }

    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

