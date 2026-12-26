package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

public final class LifestealEffect extends Effect implements Hooks.Combat {
   private final double fraction;

   private LifestealEffect(String key, double fraction) {
      super(key);
      this.fraction = fraction;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new LifestealEffect(key, Math.min(2.0, Params.sum(key, applications, "fraction", 0.0, 2.0)));
   }

   @Override
   public void onDamageDealt(EffectContext ctx, ServerPlayer attacker, LivingEntity victim, DamageSource source, float amount) {
      if (amount > 0.0F && source.is(DamageTypeTags.IS_PLAYER_ATTACK)) {
         attacker.heal((float)(amount * this.fraction));
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.percent(this.fraction));
   }
}
