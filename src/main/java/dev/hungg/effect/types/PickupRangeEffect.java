/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.item.ItemEntity
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.phys.AABB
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public final class PickupRangeEffect
extends Effect
implements Hooks.Ticking {
    private final double range;

    private PickupRangeEffect(String key, double range) {
        super(key);
        this.range = range;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new PickupRangeEffect(key, Params.sum(key, applications, "range", 0.0, 32.0));
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % 2L != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            AABB area = player.getBoundingBox().inflate(1.0 + this.range);
            for (ItemEntity item : player.level().getEntitiesOfClass(ItemEntity.class, area, i -> i.isAlive() && !i.hasPickUpDelay())) {
                item.playerTouch((Player)player);
            }
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.range));
    }
}

