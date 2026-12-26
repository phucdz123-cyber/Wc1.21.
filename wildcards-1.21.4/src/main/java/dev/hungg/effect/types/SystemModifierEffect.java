package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.config.SystemAdjust;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.List;

public final class SystemModifierEffect extends Effect implements Hooks.System {
   private final SystemModifierEffect.Kind kind;
   private final double value;

   private SystemModifierEffect(String key, SystemModifierEffect.Kind kind, double value) {
      super(key);
      this.kind = kind;
      this.value = value;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      SystemModifierEffect.Kind kind = f.enumValue("kind", SystemModifierEffect.Kind.class);
      return new SystemModifierEffect(key, kind, Params.sum(key, applications, "value", -1000.0, 1000.0));
   }

   @Override
   public SystemAdjust adjust() {
      return switch (this.kind) {
         case RARITY -> new SystemAdjust(this.value, 0, 0.0, 0, 0);
         case PITY -> new SystemAdjust(0.0, (int)Math.round(this.value), 0.0, 0, 0);
         case INTERVAL -> new SystemAdjust(0.0, 0, this.value, 0, 0);
         case REROLL_CAP -> new SystemAdjust(0.0, 0, 0.0, (int)Math.round(this.value), 0);
         case VOTE_TIME -> new SystemAdjust(0.0, 0, 0.0, 0, (int)Math.round(this.value));
         case REROLL_GRANT -> SystemAdjust.NONE;
      };
   }

   @Override
   public void apply(EffectContext ctx) {
      if (this.kind == SystemModifierEffect.Kind.REROLL_GRANT) {
         long given = ctx.counter(this.key() + "/granted");
         long wanted = Math.round(this.value);
         if (given != wanted) {
            ctx.addRerolls((int)(wanted - given));
            ctx.setCounter(this.key() + "/granted", wanted);
         }
      }
   }

   @Override
   public List<String> describeArgs() {
      return switch (this.kind) {
         case RARITY, INTERVAL -> List.of(Fmt.percent(this.value));
         default -> List.of(Fmt.num(Math.abs(this.value)));
      };
   }

   public enum Kind {
      RARITY,
      PITY,
      INTERVAL,
      REROLL_CAP,
      VOTE_TIME,
      REROLL_GRANT;
   }
}
