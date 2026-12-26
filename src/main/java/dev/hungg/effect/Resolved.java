/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 */
package dev.hungg.effect;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import java.util.List;

public record Resolved(String key, String type, Stacking stacking, List<JsonObject> applications) {
    public Resolved {
        applications = List.copyOf(applications);
    }

    public int stacks() {
        return this.applications.size();
    }
}

