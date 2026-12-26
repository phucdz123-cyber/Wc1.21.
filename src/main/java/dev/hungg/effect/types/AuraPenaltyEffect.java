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
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Aura;
import dev.hungg.effect.types.Params;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class AuraPenaltyEffect
extends Effect
implements Hooks.Damage,
Hooks.Combat {
    private final int loss;
    private final double dealt;
    private final double taken;

    private AuraPenaltyEffect(String key, int loss, double dealt, double taken) {
        super(key);
        this.loss = loss;
        this.dealt = dealt;
        this.taken = taken;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new AuraPenaltyEffect(key, f.integer("loss", 5, 0, 200), f.number("damage_dealt", 0.75, 0.0, 1.0), f.number("damage_taken", 0.75, 0.0, 10.0));
    }

    @Override
    public float modifyDamage(EffectContext ctx, LivingEntity victim, DamageSource source, float amount) {
        ServerPlayer attacker;
        Entity entity;
        ServerPlayer hurt;
        float result = amount;
        if (victim instanceof ServerPlayer && Aura.get(ctx, (hurt = (ServerPlayer)victim).getUUID()) < 0) {
            result *= (float)(1.0 + this.taken);
        }
        if ((entity = source.getEntity()) instanceof ServerPlayer && Aura.get(ctx, (attacker = (ServerPlayer)entity).getUUID()) < 0) {
            result *= (float)(1.0 - this.dealt);
        }
        return result;
    }

    @Override
    public void onPlayerHurt(EffectContext ctx, ServerPlayer victim, float amount) {
        if (amount > 0.0f) {
            Aura.add(ctx, victim.getUUID(), -this.loss);
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.dealt), Fmt.percent(this.taken));
    }
}

