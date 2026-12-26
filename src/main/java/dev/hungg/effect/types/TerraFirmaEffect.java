/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.tags.BiomeTags
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EntitySpawnReason
 *  net.minecraft.world.entity.EntityTypes
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.MobCategory
 *  net.minecraft.world.entity.animal.golem.IronGolem
 *  net.minecraft.world.entity.boss.enderdragon.EnderDragon
 *  net.minecraft.world.entity.boss.wither.WitherBoss
 *  net.minecraft.world.entity.monster.Guardian
 *  net.minecraft.world.entity.monster.warden.Warden
 *  net.minecraft.world.entity.raid.Raider
 *  net.minecraft.world.level.BlockGetter
 *  net.minecraft.world.level.Level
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
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;

public final class TerraFirmaEffect
extends Effect
implements Hooks.EntityLoad,
Hooks.Ticking {
    public static final String GOLEM_TAG = "wildcards_terra_golem";
    private static final String ROLLED_TAG = "wildcards_terra_rolled";
    private static final double NEARBY_RANGE_SQR = 1024.0;
    private static final double CLEANUP_RANGE_SQR = 16384.0;
    private static final int WORK_PER_TICK = 32;
    private static final int MAX_QUEUE = 256;
    private final double chance;
    private final int minY;
    private final int maxNearby;
    private final ArrayDeque<Mob> pending = new ArrayDeque();
    private final Set<IronGolem> golems = new HashSet<IronGolem>();

    private TerraFirmaEffect(String key, double chance, int minY, int maxNearby) {
        super(key);
        this.chance = chance;
        this.minY = minY;
        this.maxNearby = maxNearby;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new TerraFirmaEffect(key, f.number("chance", 0.5, 0.0, 1.0), f.integer("min_y", 63, -64, 400), f.integer("max_nearby", 8, 1, 100));
    }

    static boolean replaceable(Mob mob) {
        if (mob.getType().getCategory() != MobCategory.MONSTER) {
            return false;
        }
        if (mob instanceof EnderDragon || mob instanceof WitherBoss || mob instanceof Warden || mob instanceof Guardian || mob instanceof Raider) {
            return false;
        }
        return !mob.isPassenger() && !mob.isVehicle() && !mob.hasCustomName() && !mob.isPersistenceRequired();
    }

    private boolean onLand(ServerLevel level, Mob mob) {
        BlockPos pos = mob.blockPosition();
        if (level.dimension() != Level.OVERWORLD || pos.getY() <= this.minY || mob.isInWater()) {
            return false;
        }
        if (!level.hasChunkAt(pos)) {
            return false;
        }
        if (level.getBiome(pos).is(BiomeTags.IS_OCEAN)) {
            return false;
        }
        BlockPos below = pos.below();
        return !level.getBlockState(below).getCollisionShape((BlockGetter)level, below).isEmpty();
    }

    @Override
    public void onEntityLoad(EffectContext ctx, Entity entity) {
        if (entity instanceof IronGolem) {
            IronGolem golem = (IronGolem)entity;
            if (golem.entityTags().contains(GOLEM_TAG)) {
                this.golems.add(golem);
            }
            return;
        }
        if (entity instanceof Mob) {
            Mob mob = (Mob)entity;
            if (this.pending.size() < 256 && mob.getType().getCategory() == MobCategory.MONSTER && !mob.entityTags().contains(ROLLED_TAG)) {
                this.pending.add(mob);
            }
        }
    }

    @Override
    public void tick(EffectContext ctx) {
        Mob mob;
        for (int work = 0; work < 32 && (mob = this.pending.poll()) != null; ++work) {
            this.handle(mob);
        }
        if (ctx.gameTime() % 200L == 0L) {
            this.cleanUp(ctx);
        }
    }

    private void handle(Mob mob) {
        ServerLevel level;
        block5: {
            block4: {
                Level level2;
                if (mob.isRemoved() || !mob.isAlive() || !((level2 = mob.level()) instanceof ServerLevel)) break block4;
                level = (ServerLevel)level2;
                if (TerraFirmaEffect.replaceable(mob) && this.onLand(level, mob)) break block5;
            }
            return;
        }
        mob.addTag(ROLLED_TAG);
        if (mob.getRandom().nextDouble() < this.chance) {
            this.replace(level, mob);
        }
    }

    private void replace(ServerLevel level, Mob mob) {
        int near = 0;
        for (IronGolem g : this.golems) {
            if (g.isRemoved() || g.level() != level || !(g.distanceToSqr((Entity)mob) < 1024.0)) continue;
            ++near;
        }
        if (near >= this.maxNearby) {
            return;
        }
        IronGolem golem = (IronGolem)EntityTypes.IRON_GOLEM.create((Level)level, EntitySpawnReason.EVENT);
        if (golem == null) {
            return;
        }
        golem.snapTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), 0.0f);
        if (!level.noCollision((Entity)golem)) {
            return;
        }
        golem.addTag(GOLEM_TAG);
        this.golems.add(golem);
        if (!level.addFreshEntity((Entity)golem)) {
            this.golems.remove(golem);
            return;
        }
        level.sendParticles((ParticleOptions)ParticleTypes.POOF, mob.getX(), mob.getY() + 1.0, mob.getZ(), 12, 0.4, 0.6, 0.4, 0.02);
        mob.discard();
    }

    private void cleanUp(EffectContext ctx) {
        List<ServerPlayer> players = ctx.players();
        this.golems.removeIf(golem -> {
            if (golem.isRemoved()) {
                return true;
            }
            for (ServerPlayer p : players) {
                if (p.level() != golem.level() || !(p.distanceToSqr((Entity)golem) < 16384.0)) continue;
                return false;
            }
            golem.discard();
            return true;
        });
    }

    @Override
    public void remove(EffectContext ctx) {
        this.pending.clear();
        this.golems.clear();
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.chance));
    }
}

