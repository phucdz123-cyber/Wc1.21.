/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.effect.MobEffectInstance
 *  net.minecraft.world.effect.MobEffects
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class BanhMiEffect
extends Effect
implements Hooks.FoodEaten {
    private final double explodeChance;
    private final float damage;
    private final double radius;

    private BanhMiEffect(String key, double explodeChance, float damage, double radius) {
        super(key);
        this.explodeChance = explodeChance;
        this.damage = damage;
        this.radius = radius;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new BanhMiEffect(key, f.number("explode_chance", 0.01, 0.0, 1.0), (float)f.number("damage", 15.0, 0.0, 1000.0), f.number("radius", 4.0, 0.5, 16.0));
    }

    @Override
    public void onFoodEaten(EffectContext ctx, ServerPlayer player, ItemStack food) {
        ServerLevel serverLevel;
        if (!food.is((Object)Items.BREAD) || !((serverLevel = player.level()) instanceof ServerLevel)) {
            return;
        }
        ServerLevel level = serverLevel;
        switch (player.getRandom().nextInt(4)) {
            case 0: {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
                break;
            }
            case 1: {
                player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 140, 0));
                break;
            }
            case 2: {
                player.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 0));
                break;
            }
            default: {
                player.heal(0.5f);
            }
        }
        if (player.getRandom().nextDouble() < this.explodeChance) {
            this.explode(level, player);
        }
    }

    private void explode(ServerLevel level, ServerPlayer player) {
        level.sendParticles((ParticleOptions)ParticleTypes.EXPLOSION, player.getX(), player.getY() + 1.0, player.getZ(), 6, 1.2, 0.6, 1.2, 0.0);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0f, 1.0f);
        DamageSource source = level.damageSources().explosion(null, (Entity)player);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(this.radius))) {
            if (!((double)mob.distanceTo((Entity)player) <= this.radius)) continue;
            mob.hurtServer(level, source, this.damage);
        }
    }
}

