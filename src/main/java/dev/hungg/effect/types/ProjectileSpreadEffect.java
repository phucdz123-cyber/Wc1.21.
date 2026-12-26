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

public final class ProjectileSpreadEffect
extends Effect
implements Hooks.ProjectileSpread {
    private final double extra;

    private ProjectileSpreadEffect(String key, double extra) {
        super(key);
        this.extra = extra;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new ProjectileSpreadEffect(key, Params.sum(key, applications, "value", 0.0, 20.0));
    }

    @Override
    public double spreadDelta() {
        return this.extra;
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.extra));
    }
}

