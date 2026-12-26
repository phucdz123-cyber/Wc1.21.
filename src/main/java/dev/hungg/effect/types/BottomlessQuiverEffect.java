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

public final class BottomlessQuiverEffect
extends Effect
implements Hooks.FreeArrow {
    private final double chance;

    private BottomlessQuiverEffect(String key, double chance) {
        super(key);
        this.chance = chance;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new BottomlessQuiverEffect(key, Math.min(1.0, Params.sum(key, applications, "chance", 0.0, 1.0)));
    }

    @Override
    public double freeArrowChance() {
        return this.chance;
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.chance));
    }
}

