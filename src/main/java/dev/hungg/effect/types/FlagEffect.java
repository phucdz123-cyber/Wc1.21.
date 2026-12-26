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
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;

public final class FlagEffect
extends Effect
implements Hooks.Flag {
    private final String name;

    private FlagEffect(String key, String name) {
        super(key);
        this.name = name;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new FlagEffect(key, Params.fields(key, applications.get(0)).string("name"));
    }

    @Override
    public String flag() {
        return this.name;
    }
}

