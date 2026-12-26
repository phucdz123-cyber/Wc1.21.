package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

public final class BigHeadEffect extends Effect implements Hooks.Damage {
   private static final double NORMAL_HEAD_HEIGHT = 0.5;
   private final double headScale;
   private final double bonus;

   private BigHeadEffect(String key, double headScale, double bonus) {
      super(key);
      this.headScale = headScale;
      this.bonus = bonus;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new BigHeadEffect(key, f.number("head_scale", 3.0, 1.0, 10.0), f.number("headshot_bonus", 1.0, 0.0, 10.0));
   }

   @Override
   public float modifyDamage(EffectContext ctx, LivingEntity victim, DamageSource source, float amount) {
      if (victim instanceof ServerPlayer && !(amount <= 0.0F) && source.is(DamageTypeTags.IS_PROJECTILE)) {
         Entity shot = source.getDirectEntity();
         if (shot == null) {
            return amount;
         }

         double headHeight = Math.min(victim.getBbHeight(), 0.5 * this.headScale);
         boolean onHead = shot.getY() >= victim.getY() + victim.getBbHeight() - headHeight;
         return onHead ? (float)(amount * (1.0 + this.bonus)) : amount;
      } else {
         return amount;
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num((this.headScale - 1.0) * 100.0), Fmt.percent(this.bonus));
   }
}
