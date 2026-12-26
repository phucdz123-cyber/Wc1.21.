package dev.hungg.effect;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import java.util.List;

@FunctionalInterface
public interface EffectType {
   Effect create(String var1, Stacking var2, List<JsonObject> var3);
}
