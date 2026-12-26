/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;

public final class DurabilityModifierEffect
extends Effect
implements Hooks.Durability {
    private final double delta;

    private DurabilityModifierEffect(String key, double delta) {
        super(key);
        this.delta = delta;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new DurabilityModifierEffect(key, Params.sum(key, applications, "value", -10.0, 10.0));
    }

    @Override
    public double durabilityDelta() {
        return this.delta;
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.delta));
    }
}

