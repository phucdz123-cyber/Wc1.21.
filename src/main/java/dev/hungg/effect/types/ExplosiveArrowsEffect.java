/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Position
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.projectile.arrow.AbstractArrow
 *  net.minecraft.world.entity.projectile.arrow.ThrownTrident
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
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
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.ThrownTrident;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ExplosiveArrowsEffect
extends Effect
implements Hooks.ArrowHit {
    private final double radius;

    private ExplosiveArrowsEffect(String key, double radius) {
        super(key);
        this.radius = radius;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new ExplosiveArrowsEffect(key, f.number("radius", 3.0, 0.5, 16.0));
    }

    @Override
    public void onArrowHit(EffectContext ctx, AbstractArrow arrow, Entity target, Vec3 at, float damage) {
        ServerPlayer owner;
        Entity entity;
        block6: {
            block5: {
                if (arrow instanceof ThrownTrident || !((entity = arrow.getOwner()) instanceof ServerPlayer)) break block5;
                owner = (ServerPlayer)entity;
                entity = arrow.level();
                if (entity instanceof ServerLevel) break block6;
            }
            return;
        }
        ServerLevel level = (ServerLevel)entity;
        if (damage <= 0.0f) {
            return;
        }
        DamageSource source = level.damageSources().arrow(arrow, (Entity)owner);
        double reachSq = this.radius * this.radius;
        for (LivingEntity victim : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(this.radius))) {
            if (victim == target || !victim.isAlive() || victim.getBoundingBox().distanceToSqr(at) > reachSq) continue;
            victim.hurtServer(level, source, damage);
        }
        level.sendParticles((ParticleOptions)ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.playSound(null, BlockPos.containing((Position)at), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.7f, 1.3f);
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.radius));
    }
}

