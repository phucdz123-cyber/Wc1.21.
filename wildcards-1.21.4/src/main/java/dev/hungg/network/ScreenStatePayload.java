package dev.hungg.network;

import dev.hungg.Wildcards;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record ScreenStatePayload(boolean blocked) implements CustomPacketPayload {
   public static final Type<ScreenStatePayload> TYPE = new Type(Wildcards.id("screen_state"));
   public static final StreamCodec<RegistryFriendlyByteBuf, ScreenStatePayload> CODEC = StreamCodec.of((buf, p) -> p.write(buf), ScreenStatePayload::read);

   private void write(RegistryFriendlyByteBuf buf) {
      buf.writeBoolean(this.blocked);
   }

   private static ScreenStatePayload read(RegistryFriendlyByteBuf buf) {
      return new ScreenStatePayload(buf.readBoolean());
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
