/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.EntityType
 *  net.minecraft.world.entity.EntityTypes
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.Mob
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public final class IllagerTruceEffect
extends Effect
implements Hooks.Flag,
Hooks.Ticking {
    public static final String FLAG = "illager_truce";
    private static final int ANGER_TICKS = 600;

    private IllagerTruceEffect(String key) {
        super(key);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new IllagerTruceEffect(key);
    }

    @Override
    public String flag() {
        return FLAG;
    }

    public static boolean isIllager(EntityType<?> type) {
        return type == EntityTypes.PILLAGER || type == EntityTypes.VINDICATOR || type == EntityTypes.EVOKER || type == EntityTypes.RAVAGER;
    }

    public static boolean provoked(Mob mob, LivingEntity player) {
        return mob.getLastHurtByMob() == player && mob.tickCount - mob.getLastHurtByMobTimestamp() < 600;
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % 10L != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64.0), m -> IllagerTruceEffect.isIllager(m.getType()))) {
                if (mob.getTarget() != player || IllagerTruceEffect.provoked(mob, (LivingEntity)player)) continue;
                mob.setTarget(null);
            }
        }
    }
}

