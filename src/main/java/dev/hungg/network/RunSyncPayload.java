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
import dev.hungg.network.ActiveEntry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record RunSyncPayload(List<ActiveEntry> active, int rerolls, int queued, double progress, int picks) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<RunSyncPayload> TYPE = new CustomPacketPayload.Type(Wildcards.id("run_sync"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RunSyncPayload> CODEC = StreamCodec.of((buf, p) -> p.write((RegistryFriendlyByteBuf)buf), RunSyncPayload::read);

    public RunSyncPayload {
        active = List.copyOf(active);
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(this.active.size());
        for (ActiveEntry e : this.active) {
            e.write((FriendlyByteBuf)buf);
        }
        buf.writeVarInt(this.rerolls);
        buf.writeVarInt(this.queued);
        buf.writeDouble(this.progress);
        buf.writeVarInt(this.picks);
    }

    private static RunSyncPayload read(RegistryFriendlyByteBuf buf) {
        int n = buf.readVarInt();
        ArrayList<ActiveEntry> active = new ArrayList<ActiveEntry>(Math.min(n, 256));
        for (int i = 0; i < n; ++i) {
            active.add(ActiveEntry.read((FriendlyByteBuf)buf));
        }
        return new RunSyncPayload(active, buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readVarInt());
    }

    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}

