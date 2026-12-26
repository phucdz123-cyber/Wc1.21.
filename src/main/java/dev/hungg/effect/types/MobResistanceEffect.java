/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.Mob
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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

public final class MobResistanceEffect
extends Effect
implements Hooks.Damage {
    private final double reduction;

    private MobResistanceEffect(String key, double reduction) {
        super(key);
        this.reduction = Math.min(0.9, reduction);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new MobResistanceEffect(key, Params.sum(key, applications, "value", 0.0, 1.0));
    }

    @Override
    public float modifyDamage(EffectContext ctx, LivingEntity victim, DamageSource source, float amount) {
        return victim instanceof Mob ? (float)((double)amount * (1.0 - this.reduction)) : amount;
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.reduction));
    }
}

