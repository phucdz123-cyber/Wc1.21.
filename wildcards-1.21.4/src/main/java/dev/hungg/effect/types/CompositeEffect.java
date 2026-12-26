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
import java.util.ArrayList;
import java.util.List;

public final class CompositeEffect extends Effect {
   private final List<Effect> children;

   private CompositeEffect(String key, List<Effect> children) {
      super(key);
      this.children = List.copyOf(children);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      List<List<JsonObject>> byChild = new ArrayList<>();
      List<String> types = new ArrayList<>();

      for (int app = 0; app < applications.size(); app++) {
         JsonArray list = Params.fields(key, applications.get(app)).optionalArray("effects");
         if (list == null || list.isEmpty()) {
            throw new DataException("effect " + key + ": effects: a non-empty list of effects is required");
         }

         if (app > 0 && list.size() != byChild.size()) {
            throw new DataException("effect " + key + ": effects: every stack entry must list the same number of effects");
         }

         for (int i = 0; i < list.size(); i++) {
            JsonFields child = JsonFields.of(list.get(i), "effect " + key + ": effects[" + i + "]");
            String type = child.string("type");
            if (app == 0) {
               byChild.add(new ArrayList<>());
               types.add(type);
            } else if (!types.get(i).equals(type)) {
               throw new DataException("effect " + key + ": effects[" + i + "]: type changes between stack entries");
            }

            JsonObject params = child.raw().deepCopy();
            params.remove("type");
            byChild.get(i).add(params);
         }
      }

      List<Effect> children = new ArrayList<>();

      for (int i = 0; i < byChild.size(); i++) {
         children.add(EffectTypes.create(key + "/" + i, types.get(i), stacking, byChild.get(i)));
      }

      return new CompositeEffect(key, children);
   }

   public static String checkInGame(JsonObject params) {
      JsonElement list = params.get("effects");
      if (list != null && list.isJsonArray()) {
         for (JsonElement e : list.getAsJsonArray()) {
            if (e.isJsonObject() && e.getAsJsonObject().has("type")) {
               JsonObject child = e.getAsJsonObject();
               JsonObject copy = child.deepCopy();
               copy.remove("type");
               String error = EffectTypes.validateInGame(new EffectSpec(child.get("type").getAsString(), copy));
               if (error != null) {
                  return error;
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   @Override
   public List<Effect> parts() {
      List<Effect> out = new ArrayList<>();

      for (Effect c : this.children) {
         out.addAll(c.parts());
      }

      return out;
   }

   @Override
   public List<String> describeArgs() {
      List<String> out = new ArrayList<>();

      for (Effect c : this.children) {
         out.addAll(c.describeArgs());
      }

      return out;
   }
}
