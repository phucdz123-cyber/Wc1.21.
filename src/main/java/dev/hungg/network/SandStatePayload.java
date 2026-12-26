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

public record SandStatePayload(boolean active, int sand, int[] costs, int[] cooldownLeft, int[] cooldownTotal, int charging, int chargeLeft, int chargeTotal) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<SandStatePayload> TYPE = new CustomPacketPayload.Type(Wildcards.id("sand_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SandStatePayload> CODEC = StreamCodec.of((buf, p) -> p.write((RegistryFriendlyByteBuf)buf), SandStatePayload::read);
    public static final SandStatePayload OFF = new SandStatePayload(false, 0, new int[3], new int[3], new int[3], -1, 0, 0);

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(this.active);
        buf.writeVarInt(this.sand);
        for (int i = 0; i < 3; ++i) {
            buf.writeVarInt(this.costs[i]);
            buf.writeVarInt(this.cooldownLeft[i]);
            buf.writeVarInt(this.cooldownTotal[i]);
        }
        buf.writeVarInt(this.charging + 1);
        buf.writeVarInt(this.chargeLeft);
        buf.writeVarInt(this.chargeTotal);
    }

    private static SandStatePayload read(RegistryFriendlyByteBuf buf) {
        boolean active = buf.readBoolean();
        int sand = buf.readVarInt();
        int[] costs = new int[3];
        int[] left = new int[3];
        int[] total = new int[3];
        for (int i = 0; i < 3; ++i) {
            costs[i] = buf.readVarInt();
            left[i] = buf.readVarInt();
            total[i] = buf.readVarInt();
        }
        return new SandStatePayload(active, sand, costs, left, total, buf.readVarInt() - 1, buf.readVarInt(), buf.readVarInt());
    }

    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

