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

public record SandAbilityPayload(int ability) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<SandAbilityPayload> TYPE = new CustomPacketPayload.Type(Wildcards.id("sand_ability"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SandAbilityPayload> CODEC = StreamCodec.of((buf, p) -> buf.writeVarInt(p.ability), buf -> new SandAbilityPayload(buf.readVarInt()));

    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

