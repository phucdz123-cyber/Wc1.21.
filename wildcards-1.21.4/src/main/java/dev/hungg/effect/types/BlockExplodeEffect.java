package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public final class BlockExplodeEffect extends Effect implements Hooks.BlockBreak, Hooks.Ticking {
   private final double chance;
   private final int fuse;
   private final float power;
   private final List<BlockExplodeEffect.Pending> pending = new ArrayList<>();

   private BlockExplodeEffect(String key, double chance, int fuse, float power) {
      super(key);
      this.chance = chance;
      this.fuse = fuse;
      this.power = power;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new BlockExplodeEffect(
         key, Math.min(1.0, Params.sum(key, applications, "chance", 0.0, 1.0)), f.integer("fuse_ticks", 40, 1, 1200), (float)f.number("power", 2.0, 0.1, 10.0)
      );
   }

   @Override
   public boolean allowBreak(EffectContext ctx, ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
      if (!player.isCreative() && !player.isSpectator()) {
         for (BlockExplodeEffect.Pending p : this.pending) {
            if (p.level() == level && p.pos().equals(pos)) {
               return false;
            }
         }

         if (player.getRandom().nextDouble() >= this.chance) {
            return true;
         }

         this.pending
            .add(new BlockExplodeEffect.Pending(level, pos.immutable(), ctx.gameTime() + this.fuse, player.getUUID(), player.getMainHandItem().copy()));
         level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 1.0F, 1.0F);
         level.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.02);
         return false;
      } else {
         return true;
      }
   }

   @Override
   public void tick(EffectContext ctx) {
      if (!this.pending.isEmpty()) {
         long now = ctx.gameTime();

         for (BlockExplodeEffect.Pending p : List.copyOf(this.pending)) {
            if (p.fireAt() <= now) {
               this.pending.remove(p);
               this.blowUp(ctx, p);
            }
         }
      }
   }

   private void blowUp(EffectContext ctx, BlockExplodeEffect.Pending p) {
      ServerLevel level = p.level();
      BlockState state = level.getBlockState(p.pos());
      ServerPlayer breaker = ctx.server().getPlayerList().getPlayer(p.breaker());
      List<ItemStack> drops = state.isAir() ? List.of() : Block.getDrops(state, level, p.pos(), level.getBlockEntity(p.pos()), breaker, p.tool());
      if (!state.isAir()) {
         level.setBlock(p.pos(), Blocks.AIR.defaultBlockState(), 3);
      }

      level.explode(null, p.pos().getX() + 0.5, p.pos().getY() + 0.5, p.pos().getZ() + 0.5, this.power, ExplosionInteraction.TNT);

      for (ItemStack drop : drops) {
         Block.popResource(level, p.pos(), drop);
      }
   }

   @Override
   public void remove(EffectContext ctx) {
      this.pending.clear();
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.percent(this.chance), Fmt.num(this.fuse / 20.0));
   }

   private record Pending(ServerLevel level, BlockPos pos, long fireAt, UUID breaker, ItemStack tool) {
   }
}
