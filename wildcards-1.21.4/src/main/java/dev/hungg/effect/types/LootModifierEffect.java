package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class LootModifierEffect extends Effect implements Hooks.Loot {
   private final double chance;

   private LootModifierEffect(String key, double chance) {
      super(key);
      this.chance = chance;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new LootModifierEffect(key, Math.min(1.0, Params.sum(key, applications, "chance", 0.0, 1.0)));
   }

   @Override
   public void modifyDrops(EffectContext ctx, LootContext loot, List<ItemStack> drops) {
      if (!drops.isEmpty() && loot.hasParameter(LootContextParams.THIS_ENTITY) && loot.hasParameter(LootContextParams.LAST_DAMAGE_PLAYER)) {
         if (!(loot.getRandom().nextDouble() >= this.chance)) {
            List<ItemStack> copies = new ArrayList<>();

            for (ItemStack stack : drops) {
               copies.add(stack.copy());
            }

            drops.addAll(copies);
         }
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.percent(this.chance));
   }
}
