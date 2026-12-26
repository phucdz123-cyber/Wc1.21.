package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.Fmt;
import java.util.List;

public final class CameraShakeEffect extends Effect {
   private final double bonus;

   private CameraShakeEffect(String key, double bonus) {
      super(key);
      this.bonus = bonus;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new CameraShakeEffect(key, Params.sum(key, applications, "bonus", 3.0, 0.0, 50.0));
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.percent(this.bonus));
   }
}
