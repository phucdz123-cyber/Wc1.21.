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

public final class FoodModifierEffect
extends Effect
implements Hooks.Food {
    private final double delta;

    private FoodModifierEffect(String key, double delta) {
        super(key);
        this.delta = delta;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new FoodModifierEffect(key, Params.sum(key, applications, "value", -1.0, 10.0));
    }

    @Override
    public double foodDelta() {
        return this.delta;
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.delta));
    }
}

