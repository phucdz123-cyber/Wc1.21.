package dev.hungg.mixin;

import dev.hungg.effect.FrogTongue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.ShootTongue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ShootTongue.class)
public abstract class ShootTongueMixin {
   @Inject(method = "eatEntity", at = @At("HEAD"), cancellable = true)
   private void wildcards$biteAPlayer(ServerLevel level, Frog body, CallbackInfo ci) {
      Entity target = (Entity)body.getTongueTarget().orElse(null);
      if (target instanceof ServerPlayer player) {
         FrogTongue.bite(level, body, player);
         ci.cancel();
      }
   }

   @Inject(method = "tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/animal/frog/Frog;J)V", at = @At("TAIL"))
   private void wildcards$reelIn(ServerLevel level, Frog body, long timestamp, CallbackInfo ci) {
      if (body.getPose() == Pose.USING_TONGUE && body.getTongueTarget().orElse(null) instanceof ServerPlayer player && player.isAlive()) {
         FrogTongue.pull(body, player);
      }
   }
}
