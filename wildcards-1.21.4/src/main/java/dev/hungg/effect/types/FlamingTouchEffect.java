package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.state.BlockState;

public final class FlamingTouchEffect extends Effect implements Hooks.BlockTouched, Hooks.BlockBroken, Hooks.Ticking, Hooks.Flag {
   public static final String FLAG = "flaming_touch";
   private final int toolDamage;
   private final int lightTicks;
   private final Map<UUID, Long> nextLight = new HashMap<>();

   private FlamingTouchEffect(String key, JsonFields f) {
      super(key);
      this.toolDamage = f.integer("tool_damage", 2, 1, 100);
      this.lightTicks = f.integer("light_seconds", 5, 0, 600) * 20;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new FlamingTouchEffect(key, Params.fields(key, applications.get(0)));
   }

   @Override
   public String flag() {
      return "flaming_touch";
   }

   @Override
   public void onBlockTouched(EffectContext ctx, ServerPlayer player, ServerLevel level, BlockPos pos, Direction face) {
      if (this.ready(player, ctx.gameTime())) {
         if (tryLight(level, pos.relative(face), face) || tryLight(level, pos.above(), Direction.UP)) {
            this.cooldown(player, ctx.gameTime());
         }
      }
   }

   @Override
   public void onBlockBroken(EffectContext ctx, ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
      if (this.ready(player, ctx.gameTime()) && tryLight(level, pos, Direction.UP)) {
         this.cooldown(player, ctx.gameTime());
      }
   }

   private boolean ready(ServerPlayer player, long now) {
      Long next = this.nextLight.get(player.getUUID());
      return next == null || now >= next;
   }

   private void cooldown(ServerPlayer player, long now) {
      this.nextLight.put(player.getUUID(), now + this.lightTicks);
   }

   private static boolean tryLight(ServerLevel level, BlockPos at, Direction face) {
      if (!BaseFireBlock.canBePlacedAt(level, at, face)) {
         return false;
      }

      level.setBlockAndUpdate(at, BaseFireBlock.getState(level, at));
      level.playSound(null, at, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.7F, 1.2F);
      return true;
   }

   @Override
   public void tick(EffectContext ctx) {
      if (ctx.gameTime() % 20L == 0L) {
         for (ServerPlayer player : ctx.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative() && player.level() instanceof ServerLevel level) {
               for (InteractionHand hand : InteractionHand.values()) {
                  ItemStack stack = player.getItemInHand(hand);
                  if (stack.isDamageableItem() && stack.canBeHurtBy(level.damageSources().inFire())) {
                     stack.hurtAndBreak(this.toolDamage, player, hand);
                  }
               }
            }
         }
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num(this.toolDamage));
   }
}
