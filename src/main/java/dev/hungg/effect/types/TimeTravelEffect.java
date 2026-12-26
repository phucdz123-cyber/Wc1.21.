/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Position
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.resources.Identifier
 *  net.minecraft.resources.ResourceKey
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.effect.MobEffectInstance
 *  net.minecraft.world.effect.MobEffects
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.EffectManager;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class TimeTravelEffect
extends Effect
implements Hooks.Ticking,
Hooks.HitFilter {
    private static final int SAMPLE_EVERY = 20;
    private static final int MIN_AGE = 60;
    private static final int FREEZE_TICKS = 20;
    private static final Identifier SHADER = Identifier.fromNamespaceAndPath((String)"wildcards", (String)"time_rewind");
    private final int rewindSeconds;
    private final int cooldownTicks;
    private final double below;
    private final Map<UUID, ArrayDeque<Snapshot>> history = new HashMap<UUID, ArrayDeque<Snapshot>>();
    private final Map<UUID, Long> readyAt = new HashMap<UUID, Long>();
    private final Map<UUID, Pending> pending = new HashMap<UUID, Pending>();

    private TimeTravelEffect(String key, int rewindSeconds, int cooldownTicks, double below) {
        super(key);
        this.rewindSeconds = rewindSeconds;
        this.cooldownTicks = cooldownTicks;
        this.below = below;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new TimeTravelEffect(key, f.integer("seconds", 5, 1, 30), (int)Math.round(f.number("cooldown_seconds", 60.0, 0.0, 3600.0) * 20.0), f.number("health_below", 0.5, 0.05, 1.0));
    }

    @Override
    public void tick(EffectContext ctx) {
        long now = ctx.gameTime();
        List<ServerPlayer> players = ctx.players();
        for (ServerPlayer player : players) {
            Pending pending;
            if (!player.isAlive()) {
                this.history.remove(player.getUUID());
                this.pending.remove(player.getUUID());
                continue;
            }
            if (!this.pending.isEmpty() && (pending = this.pending.get(player.getUUID())) != null) {
                if (now < pending.goAt()) continue;
                this.finish(player, pending, now);
                continue;
            }
            if ((now + (long)player.getId()) % 20L == 0L) {
                this.sample(player, now);
            }
            if (!((double)player.getHealth() < (double)player.getMaxHealth() * this.below)) continue;
            this.tryRewind(ctx, player, now);
        }
        if (now % 400L == 0L && this.history.size() > players.size()) {
            HashSet<UUID> online = new HashSet<UUID>();
            for (ServerPlayer serverPlayer : players) {
                online.add(serverPlayer.getUUID());
            }
            this.history.keySet().retainAll(online);
            this.readyAt.keySet().retainAll(online);
            this.pending.keySet().retainAll(online);
        }
    }

    private void sample(ServerPlayer player, long now) {
        ArrayDeque ring = this.history.computeIfAbsent(player.getUUID(), id -> new ArrayDeque());
        ResourceKey dimension = player.level().dimension();
        if (!ring.isEmpty() && ((Snapshot)ring.peekLast()).dimension() != dimension) {
            ring.clear();
        }
        List<MobEffectInstance> effects = player.getActiveEffects().isEmpty() ? List.of() : player.getActiveEffects().stream().map(MobEffectInstance::new).toList();
        ring.addLast(new Snapshot((ResourceKey<Level>)dimension, player.position(), player.getYRot(), player.getXRot(), player.getHealth(), player.getAirSupply(), effects, now));
        while (ring.size() > this.rewindSeconds + 1) {
            ring.removeFirst();
        }
    }

    private void tryRewind(EffectContext ctx, ServerPlayer player, long now) {
        ServerLevel level;
        Snapshot old;
        ArrayDeque<Snapshot> ring;
        block7: {
            block6: {
                ring = this.history.get(player.getUUID());
                if (ring == null || ring.isEmpty() || !player.gameMode.isSurvival()) {
                    return;
                }
                if (this.readyAt.getOrDefault(player.getUUID(), 0L) > now) {
                    return;
                }
                old = ring.peekFirst();
                long age = now - old.time();
                if (age < 60L || (double)old.health() < (double)player.getMaxHealth() * this.below) {
                    return;
                }
                ServerLevel serverLevel = player.level();
                if (!(serverLevel instanceof ServerLevel)) break block6;
                level = serverLevel;
                if (old.dimension() == level.dimension()) break block7;
            }
            ring.clear();
            return;
        }
        this.readyAt.put(player.getUUID(), now + (long)this.cooldownTicks);
        ring.clear();
        this.pending.put(player.getUUID(), new Pending(old, now + 20L));
        player.addPostEffect(SHADER);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.PLAYERS, 1.0f, 1.0f);
        int length = 22;
        player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, length, 9, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, length, 128, false, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, length, 0, false, false, false));
        player.setDeltaMovement(Vec3.ZERO);
    }

    private void finish(ServerPlayer player, Pending p, long now) {
        ServerLevel serverLevel;
        this.pending.remove(player.getUUID());
        Snapshot old = p.target();
        long age = now - old.time();
        player.clearPostEffects();
        EffectManager manager = EffectManager.current();
        if (manager != null) {
            manager.onPlayerReady(player);
        }
        if (!((serverLevel = player.level()) instanceof ServerLevel)) {
            return;
        }
        ServerLevel level = serverLevel;
        Vec3 from = player.position();
        if (old.dimension() == level.dimension() && level.hasChunkAt(BlockPos.containing((Position)old.pos()))) {
            player.stopRiding();
            player.teleportTo(level, old.pos().x, old.pos().y, old.pos().z, Set.of(), old.yRot(), old.xRot(), false);
            TimeTravelEffect.burst(level, old.pos());
        }
        TimeTravelEffect.burst(level, from);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.setRemainingFireTicks(0);
        player.setAirSupply(old.air());
        player.removeAllEffects();
        for (MobEffectInstance e : old.effects()) {
            int left;
            int n = left = e.isInfiniteDuration() ? e.getDuration() : e.getDuration() - (int)age;
            if (!e.isInfiniteDuration() && left <= 0) continue;
            player.addEffect(new MobEffectInstance(e.getEffect(), left, e.getAmplifier(), e.isAmbient(), e.isVisible(), e.showIcon()));
        }
        player.setHealth(Math.min(old.health(), player.getMaxHealth()));
        this.history.remove(player.getUUID());
    }

    @Override
    public boolean ignoresHit(EffectContext ctx, LivingEntity victim, DamageSource source) {
        return !this.pending.isEmpty() && this.pending.containsKey(victim.getUUID());
    }

    private static void burst(ServerLevel level, Vec3 at) {
        level.sendParticles((ParticleOptions)ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1.0, at.z, 30, 0.4, 0.8, 0.4, 0.1);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 0.7f);
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        this.history.remove(player.getUUID());
        if (this.pending.remove(player.getUUID()) != null) {
            player.clearPostEffects();
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.rewindSeconds), Fmt.num((double)this.cooldownTicks / 20.0));
    }

    private record Pending(Snapshot target, long goAt) {
    }

    private record Snapshot(ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot, float health, int air, List<MobEffectInstance> effects, long time) {
    }
}

