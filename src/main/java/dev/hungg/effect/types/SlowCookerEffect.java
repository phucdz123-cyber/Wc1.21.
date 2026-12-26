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

public final class SlowCookerEffect
extends Effect
implements Hooks.FurnaceSpeed {
    private final double slower;

    private SlowCookerEffect(String key, double slower) {
        super(key);
        this.slower = slower;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new SlowCookerEffect(key, Params.sum(key, applications, "value", 0.0, 0.9));
    }

    @Override
    public double furnaceSpeedDelta() {
        return -this.slower;
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.slower));
    }
}

