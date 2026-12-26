/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Vec3i
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.tags.BlockTags
 *  net.minecraft.world.entity.EntitySpawnReason
 *  net.minecraft.world.entity.EntityTypes
 *  net.minecraft.world.entity.monster.Creeper
 *  net.minecraft.world.level.block.Blocks
 *  net.minecraft.world.phys.AABB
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
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public final class LeafCreepersEffect
extends Effect
implements Hooks.Ticking {
    private static final int CREEPER_CAP = 20;
    private final int radius;
    private final double chance;
    private final int interval;
    private final int maxCreepers;

    private LeafCreepersEffect(String key, int radius, double chance, int interval, int maxCreepers) {
        super(key);
        this.radius = radius;
        this.chance = chance;
        this.interval = interval;
        this.maxCreepers = maxCreepers;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new LeafCreepersEffect(key, f.integer("radius", 8, 1, 16), f.number("chance", 0.5, 0.0, 1.0), f.integer("interval_ticks", 20, 1, 1200), f.integer("max_creepers", 8, 0, 50));
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % (long)this.interval != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            if (!player.isAlive() || player.isSpectator() || player.isCreative()) continue;
            this.clearLeaves(player);
        }
    }

    private void clearLeaves(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos center = player.blockPosition();
        int existing = level.getEntitiesOfClass(Creeper.class, new AABB(center).inflate(16.0)).size();
        int spawned = 0;
        for (BlockPos pos : BlockPos.betweenClosed((BlockPos)center.offset(-this.radius, -this.radius, -this.radius), (BlockPos)center.offset(this.radius, this.radius, this.radius))) {
            if (pos.distSqr((Vec3i)center) > (double)this.radius * (double)this.radius || !level.hasChunkAt(pos) || !level.getBlockState(pos).is(BlockTags.LEAVES)) continue;
            BlockPos at = pos.immutable();
            level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            if (spawned >= this.maxCreepers || existing + spawned >= 20 || !(level.getRandom().nextDouble() < this.chance) || EntityTypes.CREEPER.spawn(level, at, EntitySpawnReason.TRIGGERED) == null) continue;
            ++spawned;
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.chance));
    }
}

