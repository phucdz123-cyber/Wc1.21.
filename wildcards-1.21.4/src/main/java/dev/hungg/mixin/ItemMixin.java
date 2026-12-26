package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public abstract class ItemMixin {
   @Inject(method = "releaseUsing", at = @At("HEAD"))
   private void wildcards$released(ItemStack stack, Level level, LivingEntity entity, int remainingTime, CallbackInfoReturnable<Boolean> cir) {
      if (entity instanceof ServerPlayer player) {
         EffectHooks.releaseUse(player, stack, stack.getUseDuration(entity) - remainingTime);
      }
   }

   @Inject(method = "use", at = @At("HEAD"), cancellable = true)
   private void wildcards$swordsNeedParry(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
      ItemStack stack = player.getItemInHand(hand);
      if (stack.is(ItemTags.SWORDS) && !EffectHooks.parryActive()) {
         cir.setReturnValue(InteractionResult.PASS);
      }
   }

   @Inject(method = "hurtEnemy", at = @At("HEAD"))
   private void wildcards$smashHit(ItemStack stack, LivingEntity mob, LivingEntity attacker, CallbackInfo ci) {
      if (EffectHooks.smashes((Item)this, attacker)) {
         ((MaceItem)Items.MACE).hurtEnemy(stack, mob, attacker);
      }
   }

   @Inject(method = "postHurtEnemy", at = @At("HEAD"))
   private void wildcards$smashAfter(ItemStack stack, LivingEntity mob, LivingEntity attacker, CallbackInfo ci) {
      if (EffectHooks.smashes((Item)this, attacker)) {
         ((MaceItem)Items.MACE).postHurtEnemy(stack, mob, attacker);
      }
   }

   @Inject(method = "getAttackDamageBonus", at = @At("HEAD"), cancellable = true)
   private void wildcards$smashBonus(Entity victim, float damage, DamageSource source, CallbackInfoReturnable<Float> cir) {
      if (source.getDirectEntity() instanceof LivingEntity attacker && EffectHooks.smashes((Item)this, attacker)) {
         cir.setReturnValue(EffectHooks.smashBonus(victim, damage, source));
      }
   }

   @Inject(method = "getItemDamageSource", at = @At("HEAD"), cancellable = true)
   private void wildcards$smashSource(LivingEntity attacker, CallbackInfoReturnable<DamageSource> cir) {
      if (EffectHooks.smashes((Item)this, attacker) && MaceItem.canSmashAttack(attacker)) {
         cir.setReturnValue(attacker.damageSources().mace(attacker));
      }
   }
}
