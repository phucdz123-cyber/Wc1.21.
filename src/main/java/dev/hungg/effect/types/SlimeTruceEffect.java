/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.monster.cubemob.AbstractCubeMob
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;

public final class SlimeTruceEffect
extends Effect
implements Hooks.Flag,
Hooks.HitFilter,
Hooks.Ticking {
    public static final String FLAG = "slime_truce";

    private SlimeTruceEffect(String key) {
        super(key);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new SlimeTruceEffect(key);
    }

    @Override
    public String flag() {
        return FLAG;
    }

    @Override
    public boolean ignoresHit(EffectContext ctx, LivingEntity victim, DamageSource source) {
        return victim instanceof ServerPlayer && source.getEntity() instanceof AbstractCubeMob;
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % 10L != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            for (AbstractCubeMob cube : player.level().getEntitiesOfClass(AbstractCubeMob.class, player.getBoundingBox().inflate(32.0))) {
                if (cube.getTarget() != player) continue;
                cube.setTarget(null);
            }
        }
    }
}

