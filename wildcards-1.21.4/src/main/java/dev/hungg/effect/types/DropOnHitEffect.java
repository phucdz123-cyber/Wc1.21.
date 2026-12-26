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
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

public final class DropOnHitEffect extends Effect implements Hooks.PlayerAttack {
   private final double chance;
   private final boolean wholeStack;

   private DropOnHitEffect(String key, double chance, boolean wholeStack) {
      super(key);
      this.chance = chance;
      this.wholeStack = wholeStack;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new DropOnHitEffect(key, Math.min(1.0, Params.sum(key, applications, "chance", 0.0, 1.0)), f.bool("whole_stack", true));
   }

   @Override
   public void onAttack(EffectContext ctx, ServerPlayer player, Entity target) {
      if (!player.getMainHandItem().isEmpty()) {
         if (!(player.getRandom().nextDouble() >= this.chance)) {
            ItemStack removed = player.getInventory().removeFromSelected(this.wholeStack);
            player.drop(removed, true, Prediction.SERVER_ONLY);
            player.resetAttackStrengthTicker();
         }
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.percent(this.chance));
   }
}
