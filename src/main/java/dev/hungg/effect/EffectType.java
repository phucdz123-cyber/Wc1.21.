/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 */
package dev.hungg.effect;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import java.util.List;

@FunctionalInterface
public interface EffectType {
    public Effect create(String var1, Stacking var2, List<JsonObject> var3);
}

