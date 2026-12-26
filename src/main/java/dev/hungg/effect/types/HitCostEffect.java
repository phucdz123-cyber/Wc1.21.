/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.damagesource.DamageSource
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
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

public final class HitCostEffect
extends Effect
implements Hooks.Combat {
    private final double amount;

    private HitCostEffect(String key, double amount) {
        super(key);
        this.amount = amount;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        Params.fields(key, applications.get(0));
        return new HitCostEffect(key, Params.sum(key, applications, "amount", 0.0, 100.0));
    }

    @Override
    public void onDamageDealt(EffectContext ctx, ServerPlayer attacker, LivingEntity victim, DamageSource source, float dealt) {
        if (!attacker.isAlive() || attacker == victim) {
            return;
        }
        attacker.hurtServer(attacker.level(), attacker.level().damageSources().generic(), (float)this.amount);
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.amount));
    }
}

