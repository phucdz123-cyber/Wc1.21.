package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public final class TimberEffect extends Effect implements Hooks.BlockBroken, Hooks.Flag {
   private final int maxLogs;
   private boolean felling;

   private TimberEffect(String key, int maxLogs) {
      super(key);
      this.maxLogs = maxLogs;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new TimberEffect(key, f.integer("max_logs", 40, 1, 500));
   }

   @Override
   public void onBlockBroken(EffectContext ctx, ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
      if (!this.felling && state.is(BlockTags.LOGS) && !player.isShiftKeyDown() && !player.isCreative() && !player.isSpectator()) {
         this.felling = true;

         try {
            Block wood = state.getBlock();
            boolean hadTool = !player.getMainHandItem().isEmpty();
            Queue<BlockPos> queue = new ArrayDeque<>();
            Set<BlockPos> seen = new HashSet<>();
            queue.add(pos);
            seen.add(pos);
            int felled = 0;

            while (!queue.isEmpty() && felled < this.maxLogs) {
               BlockPos at = queue.poll();

               for (int dx = -1; dx <= 1 && felled < this.maxLogs; dx++) {
                  for (int dy = -1; dy <= 1 && felled < this.maxLogs; dy++) {
                     for (int dz = -1; dz <= 1 && felled < this.maxLogs; dz++) {
                        BlockPos next = at.offset(dx, dy, dz);
                        if (seen.add(next) && level.getBlockState(next).is(wood) && player.gameMode.destroyBlock(next)) {
                           felled++;
                           queue.add(next);
                           if (hadTool && player.getMainHandItem().isEmpty()) {
                              return;
                           }
                        }
                     }
                  }
               }
            }
         } finally {
            this.felling = false;
         }
      }
   }

   @Override
   public String flag() {
      return "timber";
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num(this.maxLogs));
   }
}
