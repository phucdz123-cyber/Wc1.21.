/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BackstabEffect
extends Effect
implements Hooks.Damage {
    private static final double BEHIND = -0.5;
    private final double bonus;

    private BackstabEffect(String key, double bonus) {
        super(key);
        this.bonus = bonus;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new BackstabEffect(key, Params.sum(key, applications, "bonus", 1.0, 0.0, 10.0));
    }

    @Override
    public float modifyDamage(EffectContext ctx, LivingEntity victim, DamageSource source, float amount) {
        ServerPlayer attacker;
        Entity entity = source.getEntity();
        if (!(entity instanceof ServerPlayer) || (attacker = (ServerPlayer)entity) == victim || amount <= 0.0f) {
            return amount;
        }
        double yaw = Math.toRadians(victim.getYRot());
        Vec3 facing = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
        Vec3 toAttacker = new Vec3(attacker.getX() - victim.getX(), 0.0, attacker.getZ() - victim.getZ());
        double length = toAttacker.length();
        if (length < 1.0E-4 || facing.dot(toAttacker.scale(1.0 / length)) >= -0.5) {
            return amount;
        }
        Level level = victim.level();
        if (level instanceof ServerLevel) {
            ServerLevel level2 = (ServerLevel)level;
            level2.sendParticles((ParticleOptions)ParticleTypes.CRIT, victim.getX(), victim.getY() + (double)victim.getBbHeight() * 0.6, victim.getZ(), 8, 0.25, 0.25, 0.25, 0.3);
            level2.playSound(null, victim.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.8f, 0.8f);
        }
        return (float)((double)amount * (1.0 + this.bonus));
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.bonus));
    }
}

