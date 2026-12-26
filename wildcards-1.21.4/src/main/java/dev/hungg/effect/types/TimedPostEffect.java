package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class TimedPostEffect extends Effect implements Hooks.Ticking {
   private final Identifier postEffect;
   private final int intervalTicks;
   private final int minTicks;
   private final int maxTicks;
   private final String nextKey;
   private final String endKey;

   private TimedPostEffect(String key, Identifier postEffect, int intervalTicks, int minTicks, int maxTicks) {
      super(key);
      this.postEffect = postEffect;
      this.intervalTicks = intervalTicks;
      this.minTicks = minTicks;
      this.maxTicks = maxTicks;
      this.nextKey = key + "/next";
      this.endKey = key + "/end";
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      Identifier id = Params.id(f.string("effect"));
      if (id == null) {
         throw new DataException("effect " + key + ": 'effect' is not a valid post effect id");
      } else {
         int interval = f.integer("interval_seconds", 120, 10, 3600) * 20;
         int min = f.integer("min_seconds", 30, 1, 3600) * 20;
         int max = f.integer("max_seconds", 70, 1, 3600) * 20;
         if (max < min) {
            throw new DataException("effect " + key + ": max_seconds must not be below min_seconds");
         } else {
            return new TimedPostEffect(key, id, interval, min, max);
         }
      }
   }

   @Override
   public void tick(EffectContext ctx) {
      long now = ctx.gameTime();
      long next = ctx.counter(this.nextKey);
      if (next == 0L) {
         next = now + this.intervalTicks;
         ctx.setCounter(this.nextKey, next);
      }

      long end = ctx.counter(this.endKey);
      if (end > 0L && now >= end) {
         ctx.setCounter(this.endKey, 0L);

         for (ServerPlayer player : ctx.players()) {
            player.clearPostEffects();
         }
      } else if (end == 0L && now >= next) {
         int length = this.minTicks + ThreadLocalRandom.current().nextInt(this.maxTicks - this.minTicks + 1);
         ctx.setCounter(this.endKey, now + length);
         ctx.setCounter(this.nextKey, now + this.intervalTicks);

         for (ServerPlayer player : ctx.players()) {
            player.addPostEffect(this.postEffect);
         }
      }
   }

   @Override
   public void applyToPlayer(EffectContext ctx, ServerPlayer player) {
      if (ctx.counter(this.endKey) > ctx.gameTime()) {
         player.addPostEffect(this.postEffect);
      }
   }

   @Override
   public void remove(EffectContext ctx) {
      ctx.setCounter(this.nextKey, 0L);
      ctx.setCounter(this.endKey, 0L);

      for (ServerPlayer player : ctx.players()) {
         player.clearPostEffects();
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num(this.intervalTicks / 1200.0));
   }
}
