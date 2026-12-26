/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.tags.ItemTags
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.InteractionResult
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.item.MaceItem
 *  net.minecraft.world.level.Level
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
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

@Mixin(value={Item.class})
public abstract class ItemMixin {
    @Inject(method={"releaseUsing"}, at={@At(value="HEAD")})
    private void wildcards$released(ItemStack stack, Level level, LivingEntity entity, int remainingTime, CallbackInfoReturnable<Boolean> cir) {
        if (entity instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)entity;
            EffectHooks.releaseUse(player, stack, stack.getUseDuration(entity) - remainingTime);
        }
    }

    @Inject(method={"use"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$swordsNeedParry(Level level, Player player, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.is(ItemTags.SWORDS) && !EffectHooks.parryActive()) {
            cir.setReturnValue((Object)InteractionResult.PASS);
        }
    }

    @Inject(method={"hurtEnemy"}, at={@At(value="HEAD")})
    private void wildcards$smashHit(ItemStack stack, LivingEntity mob, LivingEntity attacker, CallbackInfo ci) {
        if (EffectHooks.smashes((Item)this, attacker)) {
            ((MaceItem)Items.MACE).hurtEnemy(stack, mob, attacker);
        }
    }

    @Inject(method={"postHurtEnemy"}, at={@At(value="HEAD")})
    private void wildcards$smashAfter(ItemStack stack, LivingEntity mob, LivingEntity attacker, CallbackInfo ci) {
        if (EffectHooks.smashes((Item)this, attacker)) {
            ((MaceItem)Items.MACE).postHurtEnemy(stack, mob, attacker);
        }
    }

    @Inject(method={"getAttackDamageBonus"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$smashBonus(Entity victim, float damage, DamageSource source, CallbackInfoReturnable<Float> cir) {
        LivingEntity attacker;
        Entity entity = source.getDirectEntity();
        if (entity instanceof LivingEntity && EffectHooks.smashes((Item)this, attacker = (LivingEntity)entity)) {
            cir.setReturnValue((Object)Float.valueOf(EffectHooks.smashBonus(victim, damage, source)));
        }
    }

    @Inject(method={"getItemDamageSource"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$smashSource(LivingEntity attacker, CallbackInfoReturnable<DamageSource> cir) {
        if (EffectHooks.smashes((Item)this, attacker) && MaceItem.canSmashAttack((LivingEntity)attacker)) {
            cir.setReturnValue((Object)attacker.damageSources().mace((Entity)attacker));
        }
    }
}

