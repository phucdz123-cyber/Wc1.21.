/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class WaterDamageBoostEffect
extends Effect
implements Hooks.Ticking,
Hooks.Damage {
    private final double value;
    private final double seconds;
    private final Map<UUID, Long> until = new HashMap<UUID, Long>();

    private WaterDamageBoostEffect(String key, double value, double seconds) {
        super(key);
        this.value = value;
        this.seconds = seconds;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        double seconds = Params.fields(key, applications.get(0)).number("seconds", 10.0, 0.5, 600.0);
        return new WaterDamageBoostEffect(key, Params.sum(key, applications, "value", 0.0, 10.0), seconds);
    }

    @Override
    public void tick(EffectContext ctx) {
        long end = ctx.gameTime() + Math.round(this.seconds * 20.0);
        for (ServerPlayer player : ctx.players()) {
            if (!player.isAlive() || !player.isInWater()) continue;
            this.until.put(player.getUUID(), end);
        }
    }

    @Override
    public float modifyDamage(EffectContext ctx, LivingEntity victim, DamageSource source, float amount) {
        Entity entity = source.getEntity();
        if (!(entity instanceof ServerPlayer)) {
            return amount;
        }
        ServerPlayer player = (ServerPlayer)entity;
        Long end = this.until.get(player.getUUID());
        return end != null && end >= ctx.gameTime() ? (float)((double)amount * (1.0 + this.value)) : amount;
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        this.until.remove(player.getUUID());
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.value), Fmt.num(this.seconds));
    }
}

