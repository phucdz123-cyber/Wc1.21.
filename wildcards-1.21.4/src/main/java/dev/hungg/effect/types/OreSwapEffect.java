package dev.hungg.effect.types;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;

public final class OreSwapEffect extends Effect implements Hooks.Ticking {
   private final Map<String, String> replacements;
   private final int radius;
   private final int interval;
   private Map<Block, Block> resolved;

   private OreSwapEffect(String key, Map<String, String> replacements, int radius, int interval) {
      super(key);
      this.replacements = replacements;
      this.radius = radius;
      this.interval = interval;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonObject params = applications.get(0);
      JsonFields f = Params.fields(key, params);
      JsonElement raw = params.get("replacements");
      if (raw != null && raw.isJsonObject() && !raw.getAsJsonObject().isEmpty()) {
         Map<String, String> map = new HashMap<>();

         for (Entry<String, JsonElement> entry : raw.getAsJsonObject().entrySet()) {
            if (!entry.getValue().isJsonPrimitive() || Params.id(entry.getKey()) == null || Params.id(entry.getValue().getAsString()) == null) {
               throw new DataException("effect " + key + ": replacements: '" + entry.getKey() + "' must map to a valid block id");
            }

            map.put(entry.getKey(), entry.getValue().getAsString());
         }

         return new OreSwapEffect(key, map, f.integer("radius", 16, 1, 32), f.integer("interval_ticks", 20, 1, 1200));
      } else {
         throw new DataException("effect " + key + ": replacements: expected an object of block ids");
      }
   }

   public static String checkInGame(JsonObject params) {
      if (params.has("replacements") && params.get("replacements").isJsonObject()) {
         for (Entry<String, JsonElement> entry : params.getAsJsonObject("replacements").entrySet()) {
            for (String id : new String[]{entry.getKey(), entry.getValue().isJsonPrimitive() ? entry.getValue().getAsString() : ""}) {
               Identifier parsed = Params.id(id);
               if (parsed == null || BuiltInRegistries.BLOCK.get(parsed).isEmpty()) {
                  return "replacements: unknown block '" + id + "'";
               }
            }
         }

         return null;
      } else {
         return null;
      }
   }

   private Map<Block, Block> blocks() {
      if (this.resolved == null) {
         Map<Block, Block> map = new HashMap<>();
         this.replacements
            .forEach(
               (from, to) -> map.put(
                  (Block)BuiltInRegistries.BLOCK.getValue(Identifier.parse(from)), (Block)BuiltInRegistries.BLOCK.getValue(Identifier.parse(to))
               )
            );
         this.resolved = map;
      }

      return this.resolved;
   }

   @Override
   public void tick(EffectContext ctx) {
      if (ctx.gameTime() % this.interval == 0L) {
         Map<Block, Block> swaps = this.blocks();

         for (ServerPlayer player : ctx.players()) {
            if (player.isAlive() && !player.isSpectator()) {
               ServerLevel level = player.level();
               BlockPos c = player.blockPosition();

               for (BlockPos pos : BlockPos.betweenClosed(c.offset(-this.radius, -this.radius, -this.radius), c.offset(this.radius, this.radius, this.radius))) {
                  if (!(pos.distSqr(c) > (double)this.radius * this.radius) && level.hasChunkAt(pos)) {
                     Block to = swaps.get(level.getBlockState(pos).getBlock());
                     if (to != null) {
                        level.setBlock(pos.immutable(), to.defaultBlockState(), 3);
                     }
                  }
               }
            }
         }
      }
   }
}
