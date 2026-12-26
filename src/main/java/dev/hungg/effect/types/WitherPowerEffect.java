/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.MoverType
 *  net.minecraft.world.entity.boss.wither.WitherBoss
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.entity.EntityTypeTest
 *  net.minecraft.world.level.gamerules.GameRules
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class WitherPowerEffect
extends Effect
implements Hooks.Ticking,
Hooks.Damage {
    private static final double CHARGE_BELOW = 0.75;
    private static final double HALF_DAMAGE_BELOW = 0.5;
    private static final int WINDUP_TICKS = 30;
    private static final double SPEED = 0.9;
    private static final double DISTANCE = 10.0;
    private static final int COOLDOWN_TICKS = 300;
    private static final int ESCAPE_TICKS = 60;
    private static final int SCAN_EVERY = 10;
    private static final Map<UUID, Charge> CHARGES = new HashMap<UUID, Charge>();
    private static final Map<UUID, Long> READY_AT = new HashMap<UUID, Long>();

    private WitherPowerEffect(String key) {
        super(key);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new WitherPowerEffect(key);
    }

    public static boolean busy(Mob mob) {
        return !CHARGES.isEmpty() && mob instanceof WitherBoss && CHARGES.containsKey(mob.getUUID());
    }

    @Override
    public float modifyDamage(EffectContext ctx, LivingEntity victim, DamageSource source, float amount) {
        WitherBoss wither;
        if (victim instanceof WitherBoss && (double)(wither = (WitherBoss)victim).getHealth() < (double)wither.getMaxHealth() * 0.5) {
            return amount * 0.5f;
        }
        return amount;
    }

    @Override
    public void tick(EffectContext ctx) {
        long now = ctx.gameTime();
        if (now % 10L == 0L) {
            for (ServerLevel level : ctx.server().getAllLevels()) {
                for (WitherBoss wither : new ArrayList(level.getEntities(EntityTypeTest.forClass(WitherBoss.class), w -> true))) {
                    if (CHARGES.containsKey(wither.getUUID()) || !wither.isAlive() || wither.getInvulnerableTicks() > 0 || (double)wither.getHealth() >= (double)wither.getMaxHealth() * 0.75 || READY_AT.getOrDefault(wither.getUUID(), 0L) > now) continue;
                    CHARGES.put(wither.getUUID(), new Charge(wither));
                    level.playSound(null, wither.getX(), wither.getY(), wither.getZ(), SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 3.0f, 2.0f);
                }
            }
        }
        if (CHARGES.isEmpty()) {
            return;
        }
        Iterator<Charge> it = CHARGES.values().iterator();
        while (it.hasNext()) {
            Level level;
            Charge c = it.next();
            WitherBoss wither = c.wither;
            if (wither.isRemoved() || !wither.isAlive() || !((level = wither.level()) instanceof ServerLevel)) {
                if (!wither.isRemoved()) {
                    wither.noPhysics = false;
                }
                it.remove();
                continue;
            }
            ServerLevel level2 = (ServerLevel)level;
            if (!this.step(level2, c, now)) continue;
            wither.noPhysics = false;
            READY_AT.put(wither.getUUID(), now + 300L);
            it.remove();
        }
    }

    private boolean step(ServerLevel level, Charge c, long now) {
        WitherBoss wither = c.wither;
        ++c.ticks;
        wither.setAlternativeTarget(0, 0);
        switch (c.phase.ordinal()) {
            case 0: {
                wither.setDeltaMovement(Vec3.ZERO);
                if (c.ticks % 2 == 0) {
                    level.sendParticles((ParticleOptions)ParticleTypes.FIREWORK, wither.getX(), wither.getY() + 1.5, wither.getZ(), 6, 1.2, 1.2, 1.2, 0.05);
                }
                if (c.ticks < 30) break;
                c.direction = WitherPowerEffect.aim(wither);
                c.phase = Phase.CHARGE;
                c.ticks = 0;
                wither.noPhysics = true;
                break;
            }
            case 1: {
                Vec3 move = c.direction.scale(0.9);
                WitherPowerEffect.smash(level, wither, move);
                WitherPowerEffect.push(wither, move);
                c.travelled += 0.9;
                if (!(c.travelled >= 10.0)) break;
                c.phase = Phase.ESCAPE;
                c.ticks = 0;
                break;
            }
            case 2: {
                boolean stuck;
                boolean bl = stuck = !level.noCollision((Entity)wither, wither.getBoundingBox());
                if (!stuck || c.ticks > 60) {
                    wither.setDeltaMovement(Vec3.ZERO);
                    return true;
                }
                Vec3 move = c.direction.scale(0.3);
                WitherPowerEffect.smash(level, wither, move);
                WitherPowerEffect.push(wither, move);
            }
        }
        return false;
    }

    private static void push(WitherBoss wither, Vec3 move) {
        wither.move(MoverType.SELF, move);
        wither.setDeltaMovement(move);
    }

    private static Vec3 aim(WitherBoss wither) {
        Vec3 dir;
        LivingEntity target = wither.getTarget();
        Vec3 vec3 = dir = target != null ? new Vec3(target.getX() - wither.getX(), 0.0, target.getZ() - wither.getZ()) : Vec3.ZERO;
        if (dir.lengthSqr() < 1.0E-4) {
            double yaw = Math.toRadians(wither.getYRot());
            dir = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
        }
        return dir.normalize();
    }

    private static void smash(ServerLevel level, WitherBoss wither, Vec3 move) {
        if (!((Boolean)level.getGameRules().get(GameRules.MOB_GRIEFING)).booleanValue()) {
            return;
        }
        AABB box = wither.getBoundingBox().minmax(wither.getBoundingBox().move(move));
        boolean broke = false;
        for (BlockPos pos : BlockPos.betweenClosed((BlockPos)BlockPos.containing((double)box.minX, (double)box.minY, (double)box.minZ), (BlockPos)BlockPos.containing((double)box.maxX, (double)box.maxY, (double)box.maxZ))) {
            if (!WitherBoss.canDestroy((BlockState)level.getBlockState(pos)) || !(level.getBlockState(pos).getDestroySpeed((BlockGetter)level, pos) >= 0.0f)) continue;
            broke = level.destroyBlock(pos, true, (Entity)wither) || broke;
        }
        if (broke && wither.tickCount % 4 == 0) {
            level.levelEvent(null, 1022, wither.blockPosition(), 0);
        }
    }

    @Override
    public void remove(EffectContext ctx) {
        for (Charge c : CHARGES.values()) {
            c.wither.noPhysics = false;
        }
        CHARGES.clear();
    }

    private static final class Charge {
        final WitherBoss wither;
        Phase phase = Phase.WINDUP;
        int ticks;
        Vec3 direction = Vec3.ZERO;
        double travelled;

        Charge(WitherBoss wither) {
            this.wither = wither;
        }
    }

    private static enum Phase {
        WINDUP,
        CHARGE,
        ESCAPE;

    }
}

