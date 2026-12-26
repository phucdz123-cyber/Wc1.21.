/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonArray
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 */
package dev.hungg.effect.types;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.EffectSpec;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectTypes;
import dev.hungg.effect.types.Params;
import java.util.ArrayList;
import java.util.List;

public final class CompositeEffect
extends Effect {
    private final List<Effect> children;

    private CompositeEffect(String key, List<Effect> children) {
        super(key);
        this.children = List.copyOf(children);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        ArrayList byChild = new ArrayList();
        ArrayList<String> types = new ArrayList<String>();
        for (int app = 0; app < applications.size(); ++app) {
            JsonArray list = Params.fields(key, applications.get(app)).optionalArray("effects");
            if (list == null || list.isEmpty()) {
                throw new DataException("effect " + key + ": effects: a non-empty list of effects is required");
            }
            if (app > 0 && list.size() != byChild.size()) {
                throw new DataException("effect " + key + ": effects: every stack entry must list the same number of effects");
            }
            for (int i = 0; i < list.size(); ++i) {
                JsonFields child = JsonFields.of(list.get(i), "effect " + key + ": effects[" + i + "]");
                String type = child.string("type");
                if (app == 0) {
                    byChild.add(new ArrayList());
                    types.add(type);
                } else if (!((String)types.get(i)).equals(type)) {
                    throw new DataException("effect " + key + ": effects[" + i + "]: type changes between stack entries");
                }
                JsonObject params = child.raw().deepCopy();
                params.remove("type");
                ((List)byChild.get(i)).add(params);
            }
        }
        ArrayList<Effect> children = new ArrayList<Effect>();
        for (int i = 0; i < byChild.size(); ++i) {
            children.add(EffectTypes.create(key + "/" + i, (String)types.get(i), stacking, (List)byChild.get(i)));
        }
        return new CompositeEffect(key, children);
    }

    public static String checkInGame(JsonObject params) {
        JsonElement list = params.get("effects");
        if (list == null || !list.isJsonArray()) {
            return null;
        }
        for (JsonElement e : list.getAsJsonArray()) {
            if (!e.isJsonObject() || !e.getAsJsonObject().has("type")) continue;
            JsonObject child = e.getAsJsonObject();
            JsonObject copy = child.deepCopy();
            copy.remove("type");
            String error = EffectTypes.validateInGame(new EffectSpec(child.get("type").getAsString(), copy));
            if (error == null) continue;
            return error;
        }
        return null;
    }

    @Override
    public List<Effect> parts() {
        ArrayList<Effect> out = new ArrayList<Effect>();
        for (Effect c : this.children) {
            out.addAll(c.parts());
        }
        return out;
    }

    @Override
    public List<String> describeArgs() {
        ArrayList<String> out = new ArrayList<String>();
        for (Effect c : this.children) {
            out.addAll(c.describeArgs());
        }
        return out;
    }
}

