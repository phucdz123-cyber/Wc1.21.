/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.player.Inventory
 *  net.minecraft.world.entity.projectile.Projectile
 *  net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.item.component.SwingAnimation
 *  net.minecraft.world.level.ItemLike
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.level.ItemLike;

public final class EmeraldSplashEffect
extends Effect
implements Hooks.ItemUsed,
Hooks.Ticking {
    private static final String TAG = "wildcards_emerald_";
    private static final int HOLD_WINDOW = 6;
    private final int interval;
    private final float damage;
    private final float spread;
    private final Map<UUID, Long> lastPress = new HashMap<UUID, Long>();
    private final Map<UUID, Long> nextShot = new HashMap<UUID, Long>();

    private EmeraldSplashEffect(String key, int interval, float damage, float spread) {
        super(key);
        this.interval = interval;
        this.damage = damage;
        this.spread = spread;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new EmeraldSplashEffect(key, f.integer("interval_ticks", 2, 1, 40), (float)f.number("damage", 3.0, 0.5, 100.0), (float)f.number("spread", 2.0, 0.0, 20.0));
    }

    @Override
    public void onItemUsed(EffectContext ctx, ServerPlayer player, InteractionHand hand) {
        if (!player.getItemInHand(hand).is((Object)Items.EMERALD) || player.isSpectator()) {
            return;
        }
        long now = ctx.gameTime();
        Long before = this.lastPress.put(player.getUUID(), now);
        if (before != null && before == now) {
            return;
        }
        this.throwOne(player);
        if (before != null && now - before <= 6L) {
            this.nextShot.put(player.getUUID(), now + (long)this.interval);
        } else {
            this.nextShot.remove(player.getUUID());
        }
    }

    @Override
    public void tick(EffectContext ctx) {
        if (this.nextShot.isEmpty()) {
            return;
        }
        long now = ctx.gameTime();
        Iterator<Map.Entry<UUID, Long>> it = this.nextShot.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Long> entry = it.next();
            if (now < entry.getValue()) continue;
            it.remove();
            ServerPlayer player = ctx.server().getPlayerList().getPlayer(entry.getKey());
            if (player == null || !player.isAlive() || player.isSpectator()) continue;
            this.throwOne(player);
        }
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        this.lastPress.remove(player.getUUID());
        this.nextShot.remove(player.getUUID());
    }

    private void throwOne(ServerPlayer player) {
        ServerLevel level;
        block3: {
            block2: {
                ServerLevel serverLevel = player.level();
                if (!(serverLevel instanceof ServerLevel)) break block2;
                level = serverLevel;
                if (EmeraldSplashEffect.takeEmerald(player)) break block3;
            }
            return;
        }
        Snowball ball = (Snowball)Projectile.spawnProjectileFromRotation(Snowball::new, (ServerLevel)level, (ItemStack)new ItemStack((ItemLike)Items.EMERALD), (LivingEntity)player, (float)0.0f, (float)1.5f, (float)this.spread);
        ball.addTag(TAG + this.damage);
        level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.7f, 2.0f);
        player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
    }

    private static boolean takeEmerald(ServerPlayer player) {
        if (player.getAbilities().instabuild) {
            return true;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (!held.is((Object)Items.EMERALD)) continue;
            held.shrink(1);
            return true;
        }
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); ++i) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.is((Object)Items.EMERALD)) continue;
            stack.shrink(1);
            return true;
        }
        return false;
    }

    public static boolean hit(Snowball ball, Entity target) {
        ServerLevel level;
        float amount;
        block9: {
            block8: {
                String tag2;
                amount = -1.0f;
                for (String tag2 : ball.entityTags()) {
                    if (!tag2.startsWith(TAG)) continue;
                    try {
                        amount = Float.parseFloat(tag2.substring(TAG.length()));
                    }
                    catch (NumberFormatException e) {
                        amount = 0.0f;
                    }
                }
                if (amount < 0.0f) {
                    return false;
                }
                tag2 = ball.level();
                if (!(tag2 instanceof ServerLevel)) break block8;
                level = (ServerLevel)tag2;
                if (target != ball.getOwner() && amount != 0.0f) break block9;
            }
            return true;
        }
        DamageSource source = level.damageSources().thrown((Entity)ball, ball.getOwner());
        if (target instanceof LivingEntity) {
            LivingEntity living = (LivingEntity)target;
            living.damageCooldownTime = 0;
        }
        target.hurtServer(level, source, amount);
        return true;
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(20.0 / (double)this.interval), Fmt.num(this.damage));
    }
}

