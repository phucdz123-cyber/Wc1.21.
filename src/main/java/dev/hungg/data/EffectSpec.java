/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 */
package dev.hungg.data;

import com.google.gson.JsonObject;

public record EffectSpec(String type, JsonObject params) {
    private final JsonObject params;

    public EffectSpec {
        params = params.deepCopy();
    }

    public JsonObject params() {
        return this.params.deepCopy();
    }
}

