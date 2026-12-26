package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

public final class AutoSmeltEffect extends Effect implements Hooks.Loot {
   private AutoSmeltEffect(String key) {
      super(key);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new AutoSmeltEffect(key);
   }

   static boolean isOre(BlockState state) {
      String path = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
      return path.endsWith("_ore") || path.equals("ancient_debris");
   }

   @Override
   public void modifyDrops(EffectContext ctx, LootContext loot, List<ItemStack> drops) {
      if (!drops.isEmpty() && loot.getOptional(LootContextParams.THIS_ENTITY) instanceof ServerPlayer) {
         BlockState state = (BlockState)loot.getOptional(LootContextParams.BLOCK_STATE);
         Vec3 origin = (Vec3)loot.getOptional(LootContextParams.ORIGIN);
         if (state != null && origin != null && isOre(state)) {
            ServerLevel level = loot.getLevel();
            float xp = 0.0F;

            for (int i = 0; i < drops.size(); i++) {
               ItemStack drop = drops.get(i);
               SingleRecipeInput input = new SingleRecipeInput(drop);
               Optional<RecipeHolder<SmeltingRecipe>> recipe = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level);
               if (!recipe.isEmpty()) {
                  ItemStack result = ((SmeltingRecipe)recipe.get().value()).assemble(input);
                  if (!result.isEmpty()) {
                     result.setCount(result.getCount() * drop.getCount());
                     drops.set(i, result);
                     xp += ((SmeltingRecipe)recipe.get().value()).experience() * drop.getCount();
                  }
               }
            }

            int whole = (int)Math.floor(xp);
            if (loot.getRandom().nextFloat() < xp - whole) {
               whole++;
            }

            if (whole > 0) {
               ExperienceOrb.award(level, origin, whole);
            }
         }
      }
   }
}
