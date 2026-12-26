package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class GreenThumbEffect extends Effect implements Hooks.Ticking {
   private final int radius;
   private final int intervalTicks;

   private GreenThumbEffect(String key, int radius, int intervalTicks) {
      super(key);
      this.radius = radius;
      this.intervalTicks = intervalTicks;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      int radius = f.integer("radius", 2, 1, 8);
      double seconds = f.number("interval_seconds", 3.0, 0.5, 600.0);
      int interval = (int)Math.max(10L, Math.round(seconds * 20.0 / applications.size()));
      return new GreenThumbEffect(key, radius, interval);
   }

   @Override
   public void tick(EffectContext ctx) {
      if (ctx.gameTime() % this.intervalTicks == 0L) {
         for (ServerPlayer player : ctx.players()) {
            if (player.isAlive() && !player.isSpectator() && player.level() instanceof ServerLevel level) {
               BlockPos center = player.blockPosition();
               boolean grew = false;

               for (BlockPos pos : BlockPos.betweenClosed(center.offset(-this.radius, -1, -this.radius), center.offset(this.radius, 1, this.radius))) {
                  if (level.getBlockState(pos).is(BlockTags.CROPS) && BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, pos.immutable())) {
                     grew = true;
                     level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 6, 0.3, 0.2, 0.3, 0.0);
                  }
               }

               if (grew) {
                  level.playSound(null, center, SoundEvents.BONE_MEAL_USE, SoundSource.PLAYERS, 0.7F, 1.0F);
               }
            }
         }
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num(this.radius), Fmt.num(this.intervalTicks / 20.0));
   }
}
