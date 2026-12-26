/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.BlockPos
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.EntitySpawnReason
 *  net.minecraft.world.entity.EntityType
 *  net.minecraft.world.entity.EntityTypes
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.levelgen.Heightmap$Types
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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

public final class BloodMoonEffect
extends Effect
implements Hooks.Ticking {
    private final int interval;

    private BloodMoonEffect(String key, int interval) {
        super(key);
        this.interval = interval;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        int base = f.integer("interval_ticks", 300, 20, 20000000);
        int floor = f.integer("min_interval_ticks", 100, 20, 20000000);
        int halvings = stacking == Stacking.INTENSIFY ? Math.min(applications.size() - 1, 30) : 0;
        return new BloodMoonEffect(key, Math.max(floor, base >> halvings));
    }

    private static EntityType<?> pick(ServerPlayer player) {
        return switch (player.getRandom().nextInt(3)) {
            case 0 -> EntityTypes.ZOMBIE;
            case 1 -> EntityTypes.SKELETON;
            default -> EntityTypes.SPIDER;
        };
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % (long)this.interval != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            ServerLevel level = player.level();
            if (!player.isAlive() || player.isSpectator() || player.isCreative() || level.dimension() != Level.OVERWORLD || !level.isDarkOutside() || !level.canSeeSky(player.blockPosition())) continue;
            double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
            double distance = 7.0 + player.getRandom().nextDouble() * 5.0;
            BlockPos spot = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BlockPos.containing((double)(player.getX() + Math.cos(angle) * distance), (double)player.getY(), (double)(player.getZ() + Math.sin(angle) * distance)));
            BloodMoonEffect.pick(player).spawn(level, spot, EntitySpawnReason.TRIGGERED);
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num((double)this.interval / 20.0));
    }
}

