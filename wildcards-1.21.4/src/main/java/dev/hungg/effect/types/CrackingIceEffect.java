package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class CrackingIceEffect extends Effect implements Hooks.Ticking {
   private final int iceTicks;
   private final int packedTicks;
   private final Map<GlobalPos, CrackingIceEffect.Crack> cracks = new HashMap<>();

   private static int crackId(BlockPos pos) {
      return Integer.MIN_VALUE + (pos.hashCode() & 1073741823);
   }

   private CrackingIceEffect(String key, int iceTicks, int packedTicks) {
      super(key);
      this.iceTicks = iceTicks;
      this.packedTicks = packedTicks;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new CrackingIceEffect(
         key, (int)Math.round(f.number("ice_seconds", 1.0, 0.05, 60.0) * 20.0), (int)Math.round(f.number("packed_seconds", 3.0, 0.05, 60.0) * 20.0)
      );
   }

   @Override
   public void tick(EffectContext ctx) {
      long now = ctx.gameTime();

      for (ServerPlayer player : ctx.players()) {
         if (player.isAlive() && !player.isSpectator() && player.onGround() && player.level() instanceof ServerLevel level) {
            BlockPos pos = player.getOnPos();
            BlockState state = level.getBlockState(pos);
            int ticks = state.is(Blocks.ICE) ? this.iceTicks : (state.is(Blocks.PACKED_ICE) ? this.packedTicks : 0);
            if (ticks != 0 && this.cracks.putIfAbsent(GlobalPos.of(level.dimension(), pos.immutable()), new CrackingIceEffect.Crack(now, now + ticks)) == null) {
               level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.6F, 1.6F);
            }
         }
      }

      if (!this.cracks.isEmpty()) {
         Iterator<Entry<GlobalPos, CrackingIceEffect.Crack>> it = this.cracks.entrySet().iterator();

         while (it.hasNext()) {
            Entry<GlobalPos, CrackingIceEffect.Crack> entry = it.next();
            CrackingIceEffect.Crack crack = entry.getValue();
            ServerLevel level = ctx.server().getLevel(entry.getKey().dimension());
            BlockPos pos = entry.getKey().pos();
            if (level == null) {
               it.remove();
            } else {
               BlockState state = level.getBlockState(pos);
               boolean stillIce = state.is(Blocks.ICE) || state.is(Blocks.PACKED_ICE);
               if (stillIce && now < crack.due) {
                  int stage = (int)Math.min(9L, (now - crack.start) * 10L / (crack.due - crack.start));
                  if (stage != crack.stage) {
                     crack.stage = stage;
                     level.destroyBlockProgress(crackId(pos), pos, stage);
                     if (stage == 5) {
                        level.playSound(null, pos, SoundEvents.GLASS_HIT, SoundSource.BLOCKS, 0.8F, 1.2F);
                     }
                  }
               } else {
                  it.remove();
                  level.destroyBlockProgress(crackId(pos), pos, -1);
                  if (stillIce) {
                     level.destroyBlock(pos, false);
                  }
               }
            }
         }
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num(this.iceTicks / 20.0), Fmt.num(this.packedTicks / 20.0));
   }

   private static final class Crack {
      final long start;
      final long due;
      int stage = -1;

      Crack(long start, long due) {
         this.start = start;
         this.due = due;
      }
   }
}
