package dev.hungg.data;

import com.google.gson.JsonObject;

public record EffectSpec(String type, JsonObject params) {
   public EffectSpec {
      params = params.deepCopy();
   }

   public JsonObject params() {
      return this.params.deepCopy();
   }
}
