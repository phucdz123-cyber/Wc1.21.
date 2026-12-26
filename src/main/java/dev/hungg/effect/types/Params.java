/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.Holder
 *  net.minecraft.core.registries.BuiltInRegistries
 *  net.minecraft.resources.Identifier
 *  net.minecraft.world.effect.MobEffect
 *  net.minecraft.world.entity.ai.attributes.Attribute
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.Attribute;

final class Params {
    private Params() {
    }

    static JsonFields fields(String key, JsonObject params) {
        return new JsonFields(params, "effect " + key);
    }

    static double sum(String key, List<JsonObject> applications, String field, double min, double max) {
        double total = 0.0;
        for (JsonObject app : applications) {
            total += Params.fields(key, app).number(field, min, max);
        }
        return total;
    }

    static double sum(String key, List<JsonObject> applications, String field, double def, double min, double max) {
        double total = 0.0;
        for (JsonObject app : applications) {
            total += Params.fields(key, app).number(field, def, min, max);
        }
        return total;
    }

    static Identifier id(String text) {
        try {
            return Identifier.parse((String)text);
        }
        catch (RuntimeException e) {
            return null;
        }
    }

    static Holder<Attribute> attribute(String name) {
        Identifier id = Params.id(name);
        if (id == null) {
            throw new IllegalStateException("'" + name + "' is not a valid attribute id");
        }
        return (Holder)BuiltInRegistries.ATTRIBUTE.get(id).orElseThrow(() -> new IllegalStateException("unknown attribute '" + name + "'"));
    }

    static Holder<MobEffect> mobEffect(String name) {
        Identifier id = Params.id(name);
        if (id == null) {
            throw new IllegalStateException("'" + name + "' is not a valid effect id");
        }
        return (Holder)BuiltInRegistries.MOB_EFFECT.get(id).orElseThrow(() -> new IllegalStateException("unknown mob effect '" + name + "'"));
    }

    static String checkAttribute(JsonObject params, String field) {
        if (!params.has(field) || !params.get(field).isJsonPrimitive()) {
            return null;
        }
        String name = params.get(field).getAsString();
        try {
            Params.attribute(name);
            return null;
        }
        catch (IllegalStateException e) {
            return field + ": " + e.getMessage();
        }
    }

    static String checkMobEffect(JsonObject params, String field) {
        if (!params.has(field) || !params.get(field).isJsonPrimitive()) {
            return null;
        }
        try {
            Params.mobEffect(params.get(field).getAsString());
            return null;
        }
        catch (IllegalStateException e) {
            return field + ": " + e.getMessage();
        }
    }
}

