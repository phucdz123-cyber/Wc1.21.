package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {
   @Shadow
   public ServerPlayer player;

   @Inject(method = "handlePunch", at = @At("HEAD"))
   private void wildcards$punch(ServerboundPunchPacket packet, CallbackInfo ci) {
      EffectHooks.clicked(this.player);
   }

   @Inject(method = "handleUseItem", at = @At("HEAD"))
   private void wildcards$useItem(ServerboundUseItemPacket packet, CallbackInfo ci) {
      EffectHooks.clicked(this.player);
   }
}
