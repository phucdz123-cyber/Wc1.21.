package dev.hungg.network;

import dev.hungg.Wildcards;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record SandAbilityPayload(int ability) implements CustomPacketPayload {
   public static final Type<SandAbilityPayload> TYPE = new Type(Wildcards.id("sand_ability"));
   public static final StreamCodec<RegistryFriendlyByteBuf, SandAbilityPayload> CODEC = StreamCodec.of(
      (buf, p) -> buf.writeVarInt(p.ability), buf -> new SandAbilityPayload(buf.readVarInt())
   );

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
