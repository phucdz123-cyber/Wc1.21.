package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class RandomizedRunEffect extends Effect implements Hooks.Loot {
   private static final Set<String> BANNED = Set.of(
      "air",
      "barrier",
      "light",
      "structure_void",
      "command_block",
      "chain_command_block",
      "repeating_command_block",
      "command_block_minecart",
      "structure_block",
      "jigsaw",
      "debug_stick",
      "knowledge_book",
      "test_block",
      "test_instance_block"
   );
   private static List<Item> pool;

   private RandomizedRunEffect(String key) {
      super(key);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new RandomizedRunEffect(key);
   }

   private static synchronized List<Item> pool(ServerLevel level) {
      if (pool == null) {
         List<Item> all = new ArrayList<>();

         for (Identifier id : new TreeSet(BuiltInRegistries.ITEM.keySet())) {
            Item item = (Item)BuiltInRegistries.ITEM.getValue(id);
            if (!BANNED.contains(id.getPath()) && item.isEnabled(level.enabledFeatures())) {
               all.add(item);
            }
         }

         pool = List.copyOf(all);
      }

      return pool;
   }

   @Override
   public void modifyDrops(EffectContext ctx, LootContext loot, List<ItemStack> drops) {
      if (!drops.isEmpty()) {
         BlockState state = (BlockState)loot.getOptional(LootContextParams.BLOCK_STATE);
         if (state != null) {
            String seedKey = this.key() + "/seed";
            long seed = ctx.counter(seedKey);
            if (seed == 0L) {
               seed = loot.getRandom().nextLong() | 1L;
               ctx.setCounter(seedKey, seed);
            }

            List<Item> items = pool(loot.getLevel());
            if (!items.isEmpty()) {
               long block = BuiltInRegistries.BLOCK.getKey(state.getBlock()).toString().hashCode();

               for (int i = 0; i < drops.size(); i++) {
                  ItemStack drop = drops.get(i);
                  if (!drop.isEmpty() && drop.getComponentsPatch().isEmpty()) {
                     Item item = items.get((int)Math.floorMod((long)mix(seed ^ block * -7046029254386353131L ^ i * -4417276706812531889L), (long)items.size()));
                     drops.set(i, new ItemStack(item, Math.min(drop.getCount(), item.getDefaultMaxStackSize())));
                  }
               }
            }
         }
      }
   }

   private static long mix(long z) {
      z = (z ^ z >>> 30) * -4658895280553007687L;
      z = (z ^ z >>> 27) * -7723592293110705685L;
      return z ^ z >>> 31;
   }
}
