/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.component.DataComponents
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.tags.DamageTypeTags
 *  net.minecraft.tags.ItemTags
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.damagesource.DamageTypes
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.animal.golem.IronGolem
 *  net.minecraft.world.entity.projectile.Projectile
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.achievement.Achievements;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.Stagger;
import dev.hungg.effect.types.Params;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class ParryEffect
extends Effect
implements Hooks.Flag,
Hooks.HitFilter,
Hooks.Damage,
Hooks.Ticking {
    public static final String FLAG = "parry";
    public static final double BLOCK_REDUCTION = 0.25;
    private static final double KNOCKBACK = 0.4;
    private final int windowTicks;
    private final int lockoutTicks;
    private final int staggerTicks;
    private final double bonus;
    private final int bonusTicks;
    private final Map<UUID, Press> presses = new HashMap<UUID, Press>();
    private final Map<UUID, Long> armed = new HashMap<UUID, Long>();
    private final Map<UUID, Long> disarmed = new HashMap<UUID, Long>();

    private ParryEffect(String key, int windowTicks, int lockoutTicks, int staggerTicks, double bonus, int bonusTicks) {
        super(key);
        this.windowTicks = windowTicks;
        this.lockoutTicks = lockoutTicks;
        this.staggerTicks = staggerTicks;
        this.bonus = bonus;
        this.bonusTicks = bonusTicks;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new ParryEffect(key, (int)Math.round(f.number("window_seconds", 0.4, 0.05, 2.0) * 20.0), (int)Math.round(f.number("lockout_seconds", 1.0, 0.0, 30.0) * 20.0), (int)Math.round(f.number("stagger_seconds", 0.5, 0.05, 5.0) * 20.0), f.number("bonus", 0.5, 0.0, 10.0), (int)Math.round(f.number("bonus_seconds", 5.0, 0.5, 120.0) * 20.0));
    }

    @Override
    public String flag() {
        return FLAG;
    }

    private static boolean swordUp(ServerPlayer player) {
        return player.isUsingItem() && player.getUseItem().is(ItemTags.SWORDS) && player.getUseItem().has(DataComponents.BLOCKS_ATTACKS);
    }

    private Press observe(ServerPlayer player, long now) {
        Press p = this.presses.computeIfAbsent(player.getUUID(), id -> new Press());
        boolean up = ParryEffect.swordUp(player);
        int used = player.getTicksUsingItem();
        if (up && (!p.blocking || used < p.lastUsed)) {
            boolean bl = p.window = now >= p.nextWindow;
            if (p.window) {
                p.nextWindow = now + (long)this.lockoutTicks;
            }
        } else if (!up) {
            p.window = false;
        }
        p.blocking = up;
        p.lastUsed = up ? used : 0;
        return p;
    }

    private static boolean parryable(ServerPlayer player, DamageSource source) {
        double dz;
        Entity direct = source.getDirectEntity();
        if (direct == null || !(direct instanceof LivingEntity) && !(direct instanceof Projectile)) {
            return false;
        }
        if (source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.is(DamageTypes.THORNS)) {
            return false;
        }
        Vec3 look = player.getLookAngle();
        double lx = look.x;
        double lz = look.z;
        double dx = direct.getX() - player.getX();
        if (dx * dx + (dz = direct.getZ() - player.getZ()) * dz < 1.0E-6) {
            return true;
        }
        return lx * dx + lz * dz >= 0.0;
    }

    /*
     * Enabled aggressive block sorting
     */
    @Override
    public boolean ignoresHit(EffectContext ctx, LivingEntity victim, DamageSource source) {
        Entity direct;
        ServerPlayer hitter;
        Long until;
        Entity entity;
        if (!this.disarmed.isEmpty() && (entity = source.getEntity()) instanceof ServerPlayer && (until = this.disarmed.get((hitter = (ServerPlayer)entity).getUUID())) != null && until > ctx.gameTime()) {
            return true;
        }
        if (!(victim instanceof ServerPlayer)) return false;
        ServerPlayer player = (ServerPlayer)victim;
        ServerLevel serverLevel = player.level();
        if (!(serverLevel instanceof ServerLevel)) return false;
        ServerLevel level = serverLevel;
        long now = ctx.gameTime();
        Press p = this.observe(player, now);
        if (!p.window) return false;
        if (player.getTicksUsingItem() > this.windowTicks) return false;
        if (!ParryEffect.parryable(player, source)) {
            return false;
        }
        p.window = false;
        this.armed.put(player.getUUID(), now + (long)this.bonusTicks);
        ParryEffect.spark(level, player);
        if (source.getDirectEntity() instanceof IronGolem) {
            Achievements.award(player, "parry_golem");
        }
        if ((direct = source.getDirectEntity()) instanceof ServerPlayer) {
            ServerPlayer rival = (ServerPlayer)direct;
            if (direct == source.getEntity()) {
                Vec3 away = new Vec3(rival.getX() - player.getX(), 0.0, rival.getZ() - player.getZ());
                away = away.lengthSqr() < 1.0E-6 ? player.getLookAngle().multiply(1.0, 0.0, 1.0) : away;
                away = away.normalize().scale(0.4);
                rival.push(away.x, 0.2, away.z);
                rival.connection.send((Packet)new ClientboundSetEntityMotionPacket((Entity)rival));
                this.disarmed.put(rival.getUUID(), now + (long)this.staggerTicks);
                return true;
            }
        }
        if (!(direct instanceof LivingEntity)) return true;
        LivingEntity attacker = (LivingEntity)direct;
        if (direct != source.getEntity()) return true;
        Stagger.apply(attacker, this.staggerTicks, now);
        return true;
    }

    private static Vec3 swordSpot(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        Vec3 right = new Vec3(-look.z, 0.0, look.x).normalize().scale(0.35);
        return player.getEyePosition().add(look.scale(0.75)).add(right).add(0.0, -0.3, 0.0);
    }

    private static void spark(ServerLevel level, ServerPlayer player) {
        Vec3 at = ParryEffect.swordSpot(player);
        level.sendParticles((ParticleOptions)ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 16, 0.12, 0.12, 0.12, 0.35);
        level.sendParticles((ParticleOptions)ParticleTypes.CRIT, at.x, at.y, at.z, 8, 0.12, 0.12, 0.12, 0.4);
        for (int i = 0; i < 2; ++i) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 1.0f, 1.8f);
        }
    }

    @Override
    public float modifyDamage(EffectContext ctx, LivingEntity victim, DamageSource source, float amount) {
        ServerPlayer attacker;
        Entity entity;
        if (this.armed.isEmpty() || amount <= 0.0f || !((entity = source.getEntity()) instanceof ServerPlayer) || (attacker = (ServerPlayer)entity) == victim) {
            return amount;
        }
        Long until = this.armed.get(attacker.getUUID());
        if (until == null || until <= ctx.gameTime()) {
            return amount;
        }
        this.armed.remove(attacker.getUUID());
        Level level = victim.level();
        if (level instanceof ServerLevel) {
            ServerLevel level2 = (ServerLevel)level;
            level2.sendParticles((ParticleOptions)ParticleTypes.ENCHANTED_HIT, victim.getX(), victim.getY() + (double)victim.getBbHeight() * 0.6, victim.getZ(), 14, 0.3, 0.3, 0.3, 0.3);
            level2.playSound(null, victim.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0f, 1.2f);
        }
        return (float)((double)amount * (1.0 + this.bonus));
    }

    @Override
    public void tick(EffectContext ctx) {
        long now = ctx.gameTime();
        for (ServerPlayer player : ctx.players()) {
            this.observe(player, now);
        }
        Stagger.tick(now);
        this.disarmed.values().removeIf(until -> until <= now);
        if (this.armed.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, Long>> it = this.armed.entrySet().iterator();
        while (it.hasNext()) {
            ServerLevel serverLevel;
            Map.Entry<UUID, Long> e = it.next();
            ServerPlayer player = ctx.server().getPlayerList().getPlayer(e.getKey());
            if (player == null || !player.isAlive() || e.getValue() <= now) {
                it.remove();
                continue;
            }
            if (now % 4L != 0L || !((serverLevel = player.level()) instanceof ServerLevel)) continue;
            ServerLevel level = serverLevel;
            Vec3 at = ParryEffect.swordSpot(player);
            level.sendParticles((ParticleOptions)ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 1, 0.1, 0.1, 0.1, 0.02);
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of();
    }

    private static final class Press {
        boolean blocking;
        boolean window;
        long nextWindow;
        int lastUsed;

        private Press() {
        }
    }
}

