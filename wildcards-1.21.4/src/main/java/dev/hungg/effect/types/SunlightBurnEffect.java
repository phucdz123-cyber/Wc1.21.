package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;

public final class SunlightBurnEffect extends Effect implements Hooks.Ticking {
   private final double extra;

   private SunlightBurnEffect(String key, double extra) {
      super(key);
      this.extra = extra;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new SunlightBurnEffect(key, f.number("extra_damage", 0.0, 0.0, 100.0));
   }

   @Override
   public void tick(EffectContext ctx) {
      if (ctx.gameTime() % 20L == 0L) {
         for (ServerPlayer player : ctx.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative()) {
               ServerLevel level = player.level();
               boolean sunny = level.isBrightOutside() && !level.isRaining() && level.canSeeSky(player.blockPosition());
               if (sunny && !player.isInWaterOrRain() && player.getItemBySlot(EquipmentSlot.HEAD).isEmpty()) {
                  player.setRemainingFireTicks(80);
                  if (this.extra > 0.0) {
                     player.hurtServer(level, level.damageSources().magic(), (float)this.extra);
                  }
               }
            }
         }
      }
   }

   @Override
   public List<String> describeArgs() {
      return this.extra > 0.0 ? List.of(Fmt.num(this.extra)) : List.of();
   }
}
