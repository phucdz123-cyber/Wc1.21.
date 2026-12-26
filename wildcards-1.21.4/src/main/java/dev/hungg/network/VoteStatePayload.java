package dev.hungg.network;

import dev.hungg.Wildcards;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record VoteStatePayload(int pickIndex, boolean voting, int ticksLeft, List<VoteStatePayload.Vote> votes) implements CustomPacketPayload {
   public static final Type<VoteStatePayload> TYPE = new Type(Wildcards.id("vote_state"));
   public static final StreamCodec<RegistryFriendlyByteBuf, VoteStatePayload> CODEC = StreamCodec.of((buf, p) -> p.write(buf), VoteStatePayload::read);

   public VoteStatePayload {
      votes = List.copyOf(votes);
   }

   private void write(RegistryFriendlyByteBuf buf) {
      buf.writeVarInt(this.pickIndex);
      buf.writeBoolean(this.voting);
      buf.writeVarInt(this.ticksLeft);
      buf.writeVarInt(this.votes.size());

      for (VoteStatePayload.Vote v : this.votes) {
         buf.writeUUID(v.player());
         buf.writeVarInt(v.slot());
      }
   }

   private static VoteStatePayload read(RegistryFriendlyByteBuf buf) {
      int pickIndex = buf.readVarInt();
      boolean voting = buf.readBoolean();
      int ticks = buf.readVarInt();
      int n = buf.readVarInt();
      List<VoteStatePayload.Vote> votes = new ArrayList<>(Math.min(n, 128));

      for (int i = 0; i < n; i++) {
         votes.add(new VoteStatePayload.Vote(buf.readUUID(), buf.readVarInt()));
      }

      return new VoteStatePayload(pickIndex, voting, ticks, votes);
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }

   public record Vote(UUID player, int slot) {
   }
}
