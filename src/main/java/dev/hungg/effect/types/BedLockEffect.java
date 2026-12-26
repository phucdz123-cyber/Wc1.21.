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
import java.util.List;

public final class BedLockEffect
extends Effect
implements Hooks.Flag {
    private BedLockEffect(String key) {
        super(key);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new BedLockEffect(key);
    }

    @Override
    public String flag() {
        return "bed_lock";
    }
}

