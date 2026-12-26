package dev.hungg.network;

import dev.hungg.Wildcards;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record ChoosePayload(int pickIndex, int slot) implements CustomPacketPayload {
   public static final Type<ChoosePayload> TYPE = new Type(Wildcards.id("choose"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ChoosePayload> CODEC = StreamCodec.of((buf, p) -> p.write(buf), ChoosePayload::read);

   private void write(RegistryFriendlyByteBuf buf) {
      buf.writeVarInt(this.pickIndex);
      buf.writeVarInt(this.slot);
   }

   private static ChoosePayload read(RegistryFriendlyByteBuf buf) {
      return new ChoosePayload(buf.readVarInt(), buf.readVarInt());
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
