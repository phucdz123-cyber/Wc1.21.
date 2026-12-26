package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.Hooks;
import java.util.List;

public final class KeepInventoryEffect extends Effect implements Hooks.KeepInventory {
   private KeepInventoryEffect(String key) {
      super(key);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new KeepInventoryEffect(key);
   }
}
