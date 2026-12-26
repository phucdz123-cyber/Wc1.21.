/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonArray
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 *  com.google.gson.JsonPrimitive
 */
package dev.hungg.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import dev.hungg.data.DataException;
import dev.hungg.data.DataProblems;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

public final class JsonFields {
    private final JsonObject obj;
    private String path;
    private final Set<String> used = new HashSet<String>();

    public JsonFields(JsonObject obj, String path) {
        this.obj = obj;
        this.path = path;
    }

    public static JsonFields of(JsonElement element, String path) {
        if (element == null || !element.isJsonObject()) {
            throw new DataException(path + ": expected a JSON object");
        }
        return new JsonFields(element.getAsJsonObject(), path);
    }

    public void label(String label) {
        this.path = this.path + " (" + label + ")";
    }

    public JsonObject raw() {
        return this.obj;
    }

    public boolean has(String key) {
        return this.obj.has(key) && !this.obj.get(key).isJsonNull();
    }

    private DataException fail(String key, String message) {
        return new DataException(this.path + ": " + key + ": " + message);
    }

    private JsonElement get(String key) {
        this.used.add(key);
        return this.has(key) ? this.obj.get(key) : null;
    }

    public String string(String key) {
        JsonElement e = this.get(key);
        if (e == null) {
            throw this.fail(key, "required field is missing");
        }
        return this.asString(key, e);
    }

    public String string(String key, String def) {
        JsonElement e = this.get(key);
        return e == null ? def : this.asString(key, e);
    }

    private String asString(String key, JsonElement e) {
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isString()) {
            throw this.fail(key, "expected a string");
        }
        return e.getAsString();
    }

    public boolean bool(String key, boolean def) {
        JsonElement e = this.get(key);
        if (e == null) {
            return def;
        }
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isBoolean()) {
            throw this.fail(key, "expected true or false");
        }
        return e.getAsBoolean();
    }

    public int integer(String key, int def, int min, int max) {
        JsonElement e = this.get(key);
        if (e == null) {
            return def;
        }
        double d = this.number(key, e);
        if (d != Math.rint(d)) {
            throw this.fail(key, "expected a whole number, got " + d);
        }
        if (d < (double)min || d > (double)max) {
            throw this.fail(key, "must be between " + min + " and " + max + ", got " + (long)d);
        }
        return (int)d;
    }

    public double number(String key, double min, double max) {
        JsonElement e = this.get(key);
        if (e == null) {
            throw this.fail(key, "required field is missing");
        }
        double d = this.number(key, e);
        if (d < min || d > max) {
            throw this.fail(key, "must be between " + min + " and " + max + ", got " + d);
        }
        return d;
    }

    public double number(String key, double def, double min, double max) {
        JsonElement e = this.get(key);
        if (e == null) {
            return def;
        }
        double d = this.number(key, e);
        if (d < min || d > max) {
            throw this.fail(key, "must be between " + min + " and " + max + ", got " + d);
        }
        return d;
    }

    private double number(String key, JsonElement e) {
        if (!e.isJsonPrimitive() || !e.getAsJsonPrimitive().isNumber()) {
            throw this.fail(key, "expected a number");
        }
        double d = e.getAsDouble();
        if (Double.isNaN(d) || Double.isInfinite(d)) {
            throw this.fail(key, "expected a finite number");
        }
        return d;
    }

    public JsonObject object(String key) {
        JsonElement e = this.get(key);
        if (e == null) {
            throw this.fail(key, "required field is missing");
        }
        if (!e.isJsonObject()) {
            throw this.fail(key, "expected an object");
        }
        return e.getAsJsonObject();
    }

    public JsonObject optionalObject(String key) {
        JsonElement e = this.get(key);
        if (e == null) {
            return null;
        }
        if (!e.isJsonObject()) {
            throw this.fail(key, "expected an object");
        }
        return e.getAsJsonObject();
    }

    public JsonArray optionalArray(String key) {
        JsonElement e = this.get(key);
        if (e == null) {
            return null;
        }
        if (!e.isJsonArray()) {
            throw this.fail(key, "expected a list");
        }
        return e.getAsJsonArray();
    }

    public <E extends Enum<E>> E enumValue(String key, Class<E> type) {
        JsonElement e = this.get(key);
        if (e == null) {
            throw this.fail(key, "required field is missing (one of " + JsonFields.names(type) + ")");
        }
        return this.parseEnum(key, e, type);
    }

    public <E extends Enum<E>> E enumValue(String key, Class<E> type, E def) {
        JsonElement e = this.get(key);
        return e == null ? def : this.parseEnum(key, e, type);
    }

    private <E extends Enum<E>> E parseEnum(String key, JsonElement e, Class<E> type) {
        String s = this.asString(key, e);
        try {
            return Enum.valueOf(type, s.toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException ex) {
            throw this.fail(key, "expected one of " + JsonFields.names(type) + ", got '" + s + "'");
        }
    }

    public static <E extends Enum<E>> String names(Class<E> type) {
        ArrayList<String> out = new ArrayList<String>();
        for (Enum c : (Enum[])type.getEnumConstants()) {
            out.add(c.name().toLowerCase(Locale.ROOT));
        }
        return String.join((CharSequence)", ", out);
    }

    public List<String> strings(String key) {
        JsonElement e = this.get(key);
        if (e == null) {
            return List.of();
        }
        if (e.isJsonPrimitive()) {
            return List.of(this.asString(key, e));
        }
        if (!e.isJsonArray()) {
            throw this.fail(key, "expected a string or a list of strings");
        }
        ArrayList<String> out = new ArrayList<String>();
        for (JsonElement item : e.getAsJsonArray()) {
            if (!item.isJsonPrimitive() || !((JsonPrimitive)item).isString()) {
                throw this.fail(key, "list items must be strings");
            }
            out.add(item.getAsString());
        }
        return out;
    }

    public <E extends Enum<E>> Set<E> enums(String key, Class<E> type) {
        LinkedHashSet<E> out = new LinkedHashSet<E>();
        for (String s : this.strings(key)) {
            try {
                out.add(Enum.valueOf(type, s.toUpperCase(Locale.ROOT)));
            }
            catch (IllegalArgumentException ex) {
                throw this.fail(key, "expected values from " + JsonFields.names(type) + ", got '" + s + "'");
            }
        }
        return out;
    }

    public <E extends Enum<E>> List<E> enumList(String key, Class<E> type) {
        ArrayList<E> out = new ArrayList<E>();
        for (String s : this.strings(key)) {
            try {
                out.add(Enum.valueOf(type, s.toUpperCase(Locale.ROOT)));
            }
            catch (IllegalArgumentException ex) {
                throw this.fail(key, "expected values from " + JsonFields.names(type) + ", got '" + s + "'");
            }
        }
        return out;
    }

    public void markUsed(String ... keys) {
        this.used.addAll(List.of(keys));
    }

    public void warnUnused(DataProblems problems) {
        TreeSet unknown = new TreeSet(this.obj.keySet());
        unknown.removeAll(this.used);
        for (String key : unknown) {
            problems.warn(this.path + ": unknown field '" + key + "' (ignored)");
        }
    }

    public String path() {
        return this.path;
    }
}

