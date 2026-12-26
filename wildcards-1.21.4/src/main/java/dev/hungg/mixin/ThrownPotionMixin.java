package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractThrownPotion.class)
public abstract class ThrownPotionMixin {
   @Inject(method = "affectEntitiesAround", at = @At("HEAD"))
   private void wildcards$splashWater(ServerLevel level, PotionContents potion, CallbackInfo ci) {
      if (potion.is(Potions.WATER)) {
         AbstractThrownPotion self = (AbstractThrownPotion)this;
         AABB box = self.getBoundingBox().inflate(4.0, 2.0, 4.0);

         for (ServerPlayer player : level.players()) {
            if (box.intersects(player.getBoundingBox()) && self.distanceToSqr(player) < 16.0) {
               EffectHooks.waterBottle(player);
            }
         }
      }
   }
}
