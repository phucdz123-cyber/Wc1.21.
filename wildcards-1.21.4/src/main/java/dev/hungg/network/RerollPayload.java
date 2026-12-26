package dev.hungg.network;

import dev.hungg.Wildcards;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record RerollPayload(int pickIndex, int slot) implements CustomPacketPayload {
   public static final Type<RerollPayload> TYPE = new Type(Wildcards.id("reroll"));
   public static final StreamCodec<RegistryFriendlyByteBuf, RerollPayload> CODEC = StreamCodec.of((buf, p) -> p.write(buf), RerollPayload::read);

   private void write(RegistryFriendlyByteBuf buf) {
      buf.writeVarInt(this.pickIndex);
      buf.writeVarInt(this.slot);
   }

   private static RerollPayload read(RegistryFriendlyByteBuf buf) {
      return new RerollPayload(buf.readVarInt(), buf.readVarInt());
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
