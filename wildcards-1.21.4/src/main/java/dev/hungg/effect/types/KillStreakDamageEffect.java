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
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class KillStreakDamageEffect extends Effect implements Hooks.Damage, Hooks.Combat {
   private final double perKill;
   private final int maxKills;

   private KillStreakDamageEffect(String key, double perKill, int maxKills) {
      super(key);
      this.perKill = perKill;
      this.maxKills = maxKills;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new KillStreakDamageEffect(key, Params.sum(key, applications, "per_kill", 0.0, 10.0), f.integer("max_kills", 50, 1, 100000));
   }

   private String counterKey(Player player) {
      return this.key() + "/streak/" + player.getUUID();
   }

   @Override
   public float modifyDamage(EffectContext ctx, LivingEntity victim, DamageSource source, float amount) {
      if (source.getEntity() instanceof Player attacker && !(victim instanceof Player)) {
         long streak = Math.min(this.maxKills, ctx.counter(this.counterKey(attacker)));
         return streak <= 0L ? amount : (float)(amount * (1.0 + this.perKill * streak));
      } else {
         return amount;
      }
   }

   @Override
   public void onKill(EffectContext ctx, ServerPlayer killer, LivingEntity victim) {
      if (!(victim instanceof Player)) {
         String key = this.counterKey(killer);
         ctx.setCounter(key, Math.min(this.maxKills, ctx.counter(key) + 1L));
      }
   }

   @Override
   public void onPlayerHurt(EffectContext ctx, ServerPlayer victim, float amount) {
      if (amount > 0.0F) {
         ctx.setCounter(this.counterKey(victim), 0L);
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.percent(this.perKill), Fmt.num(this.maxKills));
   }
}
