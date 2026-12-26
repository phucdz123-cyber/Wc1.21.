package dev.hungg.network;

import dev.hungg.Wildcards;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record RevealPayload(int pickIndex, int slot, CardView card) implements CustomPacketPayload {
   public static final Type<RevealPayload> TYPE = new Type(Wildcards.id("reveal"));
   public static final StreamCodec<RegistryFriendlyByteBuf, RevealPayload> CODEC = StreamCodec.of((buf, p) -> p.write(buf), RevealPayload::read);

   private void write(RegistryFriendlyByteBuf buf) {
      buf.writeVarInt(this.pickIndex);
      buf.writeVarInt(this.slot);
      this.card.write(buf);
   }

   private static RevealPayload read(RegistryFriendlyByteBuf buf) {
      return new RevealPayload(buf.readVarInt(), buf.readVarInt(), CardView.read(buf));
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
