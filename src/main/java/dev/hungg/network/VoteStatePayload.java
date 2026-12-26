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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record VoteStatePayload(int pickIndex, boolean voting, int ticksLeft, List<Vote> votes) implements CustomPacketPayload
{
    public static final CustomPacketPayload.Type<VoteStatePayload> TYPE = new CustomPacketPayload.Type(Wildcards.id("vote_state"));
    public static final StreamCodec<RegistryFriendlyByteBuf, VoteStatePayload> CODEC = StreamCodec.of((buf, p) -> p.write((RegistryFriendlyByteBuf)buf), VoteStatePayload::read);

    public VoteStatePayload {
        votes = List.copyOf(votes);
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(this.pickIndex);
        buf.writeBoolean(this.voting);
        buf.writeVarInt(this.ticksLeft);
        buf.writeVarInt(this.votes.size());
        for (Vote v : this.votes) {
            buf.writeUUID(v.player());
            buf.writeVarInt(v.slot());
        }
    }

    private static VoteStatePayload read(RegistryFriendlyByteBuf buf) {
        int pickIndex = buf.readVarInt();
        boolean voting = buf.readBoolean();
        int ticks = buf.readVarInt();
        int n = buf.readVarInt();
        ArrayList<Vote> votes = new ArrayList<Vote>(Math.min(n, 128));
        for (int i = 0; i < n; ++i) {
            votes.add(new Vote(buf.readUUID(), buf.readVarInt()));
        }
        return new VoteStatePayload(pickIndex, voting, ticks, votes);
    }

    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public record Vote(UUID player, int slot) {
    }
}

