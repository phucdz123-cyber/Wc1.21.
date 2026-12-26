package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class EfficientExcavatorEffect extends Effect implements Hooks.BlockBroken {
   private boolean digging;

   private EfficientExcavatorEffect(String key) {
      super(key);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new EfficientExcavatorEffect(key);
   }

   private static boolean rightTool(ItemStack tool, BlockState state) {
      return !tool.isEmpty() && tool.getDestroySpeed(state) > 1.0F && tool.isCorrectToolForDrops(state);
   }

   @Override
   public void onBlockBroken(EffectContext ctx, ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
      if (!this.digging && !player.isShiftKeyDown() && !player.isCreative() && !player.isSpectator()) {
         if (rightTool(player.getMainHandItem(), state)) {
            if (!state.is(BlockTags.LOGS) || !ctx.hasFlag("timber")) {
               Axis face = faceAxis(player, pos);
               this.digging = true;

               try {
                  for (int a = -1; a <= 1; a++) {
                     for (int b = -1; b <= 1; b++) {
                        if (a != 0 || b != 0) {
                           BlockPos next = switch (face) {
                              case X -> pos.offset(0, a, b);
                              case Y -> pos.offset(a, 0, b);
                              case Z -> pos.offset(a, b, 0);
                              default -> throw new MatchException(null, null);
                           };
                           BlockState neighbour = level.getBlockState(next);
                           if (!neighbour.isAir()
                              && !neighbour.hasBlockEntity()
                              && neighbour.getFluidState().isEmpty()
                              && !(neighbour.getDestroySpeed(level, next) < 0.0F)
                              && rightTool(player.getMainHandItem(), neighbour)) {
                              player.gameMode.destroyBlock(next);
                              if (player.getMainHandItem().isEmpty()) {
                                 return;
                              }
                           }
                        }
                     }
                  }
               } finally {
                  this.digging = false;
               }
            }
         }
      }
   }

   static Axis faceAxis(ServerPlayer player, BlockPos pos) {
      Vec3 eye = player.getEyePosition();
      Vec3 look = player.getLookAngle();
      double[] entry = new double[3];
      double[] dir = new double[]{look.x, look.y, look.z};
      double[] from = new double[]{eye.x, eye.y, eye.z};
      double[] low = new double[]{pos.getX(), pos.getY(), pos.getZ()};
      Axis best = null;
      double bestEntry = Double.NEGATIVE_INFINITY;

      for (int i = 0; i < 3; i++) {
         if (!(Math.abs(dir[i]) < 1.0E-6)) {
            entry[i] = ((dir[i] > 0.0 ? low[i] : low[i] + 1.0) - from[i]) / dir[i];
            if (entry[i] > bestEntry) {
               bestEntry = entry[i];
               best = Axis.values()[i];
            }
         }
      }

      return best != null ? best : Direction.getApproximateNearest(look).getAxis();
   }
}
