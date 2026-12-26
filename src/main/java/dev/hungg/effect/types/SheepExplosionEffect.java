/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Position
 *  net.minecraft.core.particles.BlockParticleOption
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.core.registries.BuiltInRegistries
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.animal.sheep.Sheep
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.Stagger;
import dev.hungg.effect.types.Params;
import dev.hungg.effect.types.SandVisuals;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Position;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class SheepExplosionEffect
extends Effect
implements Hooks.Ticking {
    private final double triggerDistance;
    private final int fuseTicks;
    private final double radius;
    private final float damage;
    private final Map<UUID, Fuse> fuses = new HashMap<UUID, Fuse>();

    private SheepExplosionEffect(String key, JsonFields f) {
        super(key);
        this.triggerDistance = f.number("trigger_distance", 3.0, 0.5, 16.0);
        this.fuseTicks = (int)Math.round(f.number("fuse_seconds", 0.5, 0.05, 10.0) * 20.0);
        this.radius = f.number("radius", 4.0, 1.0, 16.0);
        this.damage = (float)f.number("damage", 10.0, 0.0, 1000.0);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new SheepExplosionEffect(key, Params.fields(key, applications.get(0)));
    }

    @Override
    public void tick(EffectContext ctx) {
        long now = ctx.gameTime();
        Stagger.tick(now);
        if (now % 5L == 0L) {
            for (ServerPlayer player : ctx.players()) {
                Object object;
                if (!player.isAlive() || player.isSpectator() || !((object = player.level()) instanceof ServerLevel)) continue;
                ServerLevel level = object;
                object = level.getEntitiesOfClass(Sheep.class, player.getBoundingBox().inflate(this.triggerDistance), s -> this.canLight((Sheep)s) && (double)s.distanceTo((Entity)player) <= this.triggerDistance).iterator();
                while (object.hasNext()) {
                    Sheep sheep = (Sheep)object.next();
                    this.light(level, sheep, now);
                }
            }
        }
        if (this.fuses.isEmpty()) {
            return;
        }
        ArrayList due = new ArrayList();
        this.fuses.values().removeIf(fuse -> {
            Level patt0$temp;
            if (!fuse.sheep().isAlive()) {
                return true;
            }
            if (now >= fuse.end()) {
                due.add(fuse);
                return true;
            }
            if (now % 2L == 0L && (patt0$temp = fuse.sheep().level()) instanceof ServerLevel) {
                ServerLevel level = (ServerLevel)patt0$temp;
                Vec3 at = fuse.sheep().position().add(0.0, (double)fuse.sheep().getBbHeight() * 0.6, 0.0);
                level.sendParticles((ParticleOptions)SheepExplosionEffect.woolParticle(fuse.sheep()), at.x, at.y, at.z, 3, 0.3, 0.2, 0.3, 0.02);
            }
            return false;
        });
        for (Fuse fuse2 : due) {
            Level level;
            if (!fuse2.sheep().isAlive() || !((level = fuse2.sheep().level()) instanceof ServerLevel)) continue;
            ServerLevel level2 = (ServerLevel)level;
            this.explode(level2, fuse2.sheep(), now);
        }
    }

    private boolean canLight(Sheep sheep) {
        return sheep.isAlive() && !sheep.isSheared() && !this.fuses.containsKey(sheep.getUUID());
    }

    private void light(ServerLevel level, Sheep sheep, long now) {
        this.fuses.put(sheep.getUUID(), new Fuse(sheep, now + (long)this.fuseTicks));
        Stagger.apply((LivingEntity)sheep, this.fuseTicks + 5, now);
        level.playSound(null, sheep.blockPosition(), SoundEvents.CREEPER_PRIMED, SoundSource.NEUTRAL, 0.8f, 1.5f);
    }

    private void explode(ServerLevel level, Sheep sheep, long now) {
        Vec3 center = sheep.position().add(0.0, (double)(sheep.getBbHeight() / 2.0f), 0.0);
        sheep.setSheared(true);
        Stagger.release((Mob)sheep);
        this.wool(level, sheep, center);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, sheep.getBoundingBox().inflate(this.radius), e -> e != sheep && e.isAlive() && !e.isSpectator())) {
            double distance;
            if (target instanceof Sheep) {
                Sheep other = (Sheep)target;
                if (!this.canLight(other)) continue;
                this.light(level, other, now);
                continue;
            }
            if (!(target instanceof Player) && !(target instanceof Mob) || (distance = Math.sqrt(target.getBoundingBox().distanceToSqr(center))) > this.radius) continue;
            double power = 1.0 - distance / this.radius;
            target.hurtServer(level, level.damageSources().explosion((Entity)sheep, null), (float)((double)this.damage * power));
            SandVisuals.push((Entity)target, center, 0.5 * power);
        }
    }

    private static BlockState woolBlock(Sheep sheep) {
        Block wool = BuiltInRegistries.BLOCK.getOptional(Identifier.withDefaultNamespace((String)(sheep.getColor().getName() + "_wool"))).orElseGet(() -> (Block)BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace((String)"white_wool")));
        return wool.defaultBlockState();
    }

    private static BlockParticleOption woolParticle(Sheep sheep) {
        return new BlockParticleOption(ParticleTypes.BLOCK, SheepExplosionEffect.woolBlock(sheep));
    }

    private void wool(ServerLevel level, Sheep sheep, Vec3 center) {
        BlockParticleOption particle = SheepExplosionEffect.woolParticle(sheep);
        level.sendParticles((ParticleOptions)particle, center.x, center.y, center.z, 120, this.radius * 0.3, 0.6, this.radius * 0.3, 0.3);
        for (double ring = 1.5; ring <= this.radius; ring += 1.5) {
            int points = (int)(ring * 6.0);
            for (int i = 0; i < points; ++i) {
                double angle = (double)i * Math.PI * 2.0 / (double)points;
                double dx = Math.cos(angle);
                double dz = Math.sin(angle);
                level.sendParticles((ParticleOptions)particle, center.x + dx * ring, center.y - 0.2, center.z + dz * ring, 0, dx, 0.2, dz, 0.4);
            }
        }
        level.sendParticles((ParticleOptions)ParticleTypes.POOF, center.x, center.y, center.z, 20, this.radius * 0.2, 0.3, this.radius * 0.2, 0.06);
        level.playSound(null, BlockPos.containing((Position)center), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 1.0f, 1.3f);
        level.playSound(null, BlockPos.containing((Position)center), SoundEvents.WOOL_BREAK, SoundSource.NEUTRAL, 1.5f, 0.6f);
        SandVisuals.flyingBlocks(level, center, this.radius, SheepExplosionEffect.woolBlock(sheep), 10);
    }

    @Override
    public void remove(EffectContext ctx) {
        for (Fuse fuse : this.fuses.values()) {
            Stagger.release((Mob)fuse.sheep());
        }
        this.fuses.clear();
        super.remove(ctx);
    }

    private record Fuse(Sheep sheep, long end) {
    }
}

