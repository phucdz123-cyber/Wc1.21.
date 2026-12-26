/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.TamableAnimal
 *  net.minecraft.world.entity.decoration.ArmorStand
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.phys.AABB
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class GoombaStompEffect
extends Effect
implements Hooks.Ticking {
    private static final int COOLDOWN_TICKS = 5;
    private final double minDamage;
    private final double maxDamage;
    private final double bounce;
    private final double bounceHeld;
    private final Map<UUID, Double> lastFall = new HashMap<UUID, Double>();
    private final Map<UUID, Long> cooldownUntil = new HashMap<UUID, Long>();
    private final Map<UUID, Double> lastY = new HashMap<UUID, Double>();

    private GoombaStompEffect(String key, double minDamage, double maxDamage, double bounce, double bounceHeld) {
        super(key);
        this.minDamage = minDamage;
        this.maxDamage = maxDamage;
        this.bounce = bounce;
        this.bounceHeld = bounceHeld;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new GoombaStompEffect(key, f.number("min_damage", 2.0, 0.0, 100.0), f.number("max_damage", 40.0, 1.0, 1000.0), f.number("bounce", 0.6, 0.1, 3.0), f.number("bounce_held", 0.95, 0.1, 3.0));
    }

    @Override
    public void tick(EffectContext ctx) {
        long now = ctx.gameTime();
        for (ServerPlayer player : ctx.players()) {
            double drop;
            ServerLevel serverLevel;
            UUID id = player.getUUID();
            double fallSeen = Math.max(player.fallDistance, this.lastFall.getOrDefault(id, 0.0));
            this.lastFall.put(id, player.fallDistance);
            Double before = this.lastY.put(id, player.getY());
            if (before == null || player.isSpectator() || player.isShiftKeyDown() || player.isInWater() || player.getAbilities().flying || !((serverLevel = player.level()) instanceof ServerLevel)) continue;
            ServerLevel level = serverLevel;
            if (this.cooldownUntil.getOrDefault(id, 0L) > now || (drop = before - player.getY()) < 0.01) continue;
            AABB box = player.getBoundingBox();
            AABB swept = box.minmax(box.move(0.0, drop, 0.0)).expandTowards(0.0, -0.2, 0.0);
            LivingEntity best = null;
            for (LivingEntity e2 : level.getEntitiesOfClass(LivingEntity.class, swept, e -> GoombaStompEffect.stompable(player, e))) {
                double top = e2.getBoundingBox().maxY;
                if (before < top - 0.25 || player.getY() > top + 0.15 || best != null && !(top > best.getBoundingBox().maxY)) continue;
                best = e2;
            }
            if (best == null) continue;
            this.stomp(player, best, level, Math.max(fallSeen, drop), now);
        }
    }

    private static boolean stompable(ServerPlayer player, LivingEntity e) {
        TamableAnimal pet;
        if (e == player || !e.isAlive() || e instanceof ArmorStand || e.isSpectator()) {
            return false;
        }
        if (e.hasPassenger((Entity)player) || player.hasPassenger((Entity)e) || player.getVehicle() == e) {
            return false;
        }
        return !(e instanceof TamableAnimal && (pet = (TamableAnimal)e).isOwnedBy((LivingEntity)player));
    }

    private void stomp(ServerPlayer player, LivingEntity victim, ServerLevel level, double fall, long now) {
        this.cooldownUntil.put(player.getUUID(), now + 5L);
        float damage = (float)Math.min(this.maxDamage, Math.max(this.minDamage, fall));
        victim.hurtServer(level, level.damageSources().playerAttack((Player)player), damage);
        boolean held = player.getLastClientInput().jump();
        Vec3 v = player.getDeltaMovement();
        player.setDeltaMovement(v.x, held ? this.bounceHeld : this.bounce, v.z);
        player.connection.send((Packet)new ClientboundSetEntityMotionPacket((Entity)player));
        player.resetFallDistance();
        this.lastFall.put(player.getUUID(), 0.0);
        double top = victim.getBoundingBox().maxY;
        level.sendParticles((ParticleOptions)ParticleTypes.CLOUD, victim.getX(), top, victim.getZ(), 8, 0.25, 0.05, 0.25, 0.05);
        level.playSound(null, victim.getX(), top, victim.getZ(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 1.0f, held ? 1.5f : 1.2f);
    }

    @Override
    public List<String> describeArgs() {
        return List.of();
    }
}

