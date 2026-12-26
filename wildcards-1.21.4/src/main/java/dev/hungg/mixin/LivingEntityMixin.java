package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.gameevent.GameEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
   @Unique
   private ItemStack wildcards$bite = ItemStack.EMPTY;
   @Shadow
   protected int fallFlyTicks;

   @Shadow
   protected abstract boolean canGlide();

   @Inject(method = "updateFallFlying", at = @At("HEAD"), cancellable = true)
   private void wildcards$glideUpdateWithoutWings(CallbackInfo ci) {
      LivingEntity self = (LivingEntity)this;
      if (self instanceof Player && EffectHooks.gliderActive()) {
         for (EquipmentSlot slot : EquipmentSlot.VALUES) {
            if (LivingEntity.canGlideUsing(self.getItemBySlot(slot), slot)) {
               return;
            }
         }

         self.checkFallDistanceAccumulation();
         if (!self.level().isClientSide()) {
            if (!this.canGlide()) {
               self.stopFallFlying();
            } else if ((this.fallFlyTicks + 1) % 10 == 0) {
               self.gameEvent(GameEvent.ELYTRA_GLIDE);
            }
         }

         ci.cancel();
      }
   }

   @ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
   private float wildcards$modifyDamage(float damage, ServerLevel level, DamageSource source) {
      return EffectHooks.modifyDamage((LivingEntity)this, source, damage);
   }

   @Inject(method = "hurtServer", at = @At("HEAD"), cancellable = true)
   private void wildcards$ignoreHit(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir) {
      if (EffectHooks.ignoresHit((LivingEntity)this, source)) {
         cir.setReturnValue(false);
      }
   }

   @Redirect(
      method = "hurtServer",
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/item/component/BlocksAttacks;onBlocked(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/LivingEntity;)V"
      )
   )
   private void wildcards$swordBlockHurts(BlocksAttacks blocksAttacks, ServerLevel level, LivingEntity user) {
      blocksAttacks.onBlocked(level, user);
      if (user instanceof ServerPlayer player && user.getUseItem().is(ItemTags.SWORDS)) {
         player.connection
            .send(
               new ClientboundSoundPacket(
                  Holder.direct(SoundEvents.PLAYER_HURT),
                  SoundSource.PLAYERS,
                  player.getX(),
                  player.getY(),
                  player.getZ(),
                  1.0F,
                  1.0F,
                  player.getRandom().nextLong()
               )
            );
      }
   }

   @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
   private void wildcards$saveFromDeath(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
      if (EffectHooks.savesFromDeath((LivingEntity)this, source)) {
         cir.setReturnValue(true);
      }
   }

   @Inject(method = "completeUsingItem", at = @At("RETURN"))
   private void wildcards$biteDone(CallbackInfo ci) {
      EffectHooks.eatEnd();
      if (!this.wildcards$bite.isEmpty() && this instanceof ServerPlayer player) {
         ItemStack bite = this.wildcards$bite;
         this.wildcards$bite = ItemStack.EMPTY;
         EffectHooks.ateFood(player, bite);
      }
   }

   @Inject(method = "completeUsingItem", at = @At("HEAD"))
   private void wildcards$drank(CallbackInfo ci) {
      if (this instanceof ServerPlayer player && player.isUsingItem()) {
         if (player.getUseItem().has(DataComponents.FOOD)) {
            EffectHooks.eatStart(player, player.getUseItem());
            this.wildcards$bite = player.getUseItem().copyWithCount(1);
         }

         if (((PotionContents)player.getUseItem().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)).is(Potions.WATER)) {
            EffectHooks.waterBottle(player);
         }
      }
   }
}
