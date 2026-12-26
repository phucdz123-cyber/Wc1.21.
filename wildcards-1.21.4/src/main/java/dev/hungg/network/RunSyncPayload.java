package dev.hungg.network;

import dev.hungg.Wildcards;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record RunSyncPayload(List<ActiveEntry> active, int rerolls, int queued, double progress, int picks) implements CustomPacketPayload {
   public static final Type<RunSyncPayload> TYPE = new Type(Wildcards.id("run_sync"));
   public static final StreamCodec<RegistryFriendlyByteBuf, RunSyncPayload> CODEC = StreamCodec.of((buf, p) -> p.write(buf), RunSyncPayload::read);

   public RunSyncPayload {
      active = List.copyOf(active);
   }

   private void write(RegistryFriendlyByteBuf buf) {
      buf.writeVarInt(this.active.size());

      for (ActiveEntry e : this.active) {
         e.write(buf);
      }

      buf.writeVarInt(this.rerolls);
      buf.writeVarInt(this.queued);
      buf.writeDouble(this.progress);
      buf.writeVarInt(this.picks);
   }

   private static RunSyncPayload read(RegistryFriendlyByteBuf buf) {
      int n = buf.readVarInt();
      List<ActiveEntry> active = new ArrayList<>(Math.min(n, 256));

      for (int i = 0; i < n; i++) {
         active.add(ActiveEntry.read(buf));
      }

      return new RunSyncPayload(active, buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readVarInt());
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
