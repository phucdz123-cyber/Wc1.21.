package dev.hungg.network;

import dev.hungg.Wildcards;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload.Type;

public record RequestSyncPayload() implements CustomPacketPayload {
   public static final Type<RequestSyncPayload> TYPE = new Type(Wildcards.id("request_sync"));
   public static final StreamCodec<RegistryFriendlyByteBuf, RequestSyncPayload> CODEC = StreamCodec.of((buf, p) -> p.write(buf), RequestSyncPayload::read);

   private void write(RegistryFriendlyByteBuf buf) {
   }

   private static RequestSyncPayload read(RegistryFriendlyByteBuf buf) {
      return new RequestSyncPayload();
   }

   public Type<? extends CustomPacketPayload> type() {
      return TYPE;
   }
}
