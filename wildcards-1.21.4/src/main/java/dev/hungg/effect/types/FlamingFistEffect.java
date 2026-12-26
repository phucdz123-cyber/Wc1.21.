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
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.phys.Vec3;

public final class FlamingFistEffect extends Effect implements Hooks.PlayerAttack, Hooks.Ticking {
   private final int fireSeconds;
   private final int cookTicks;
   private final Map<UUID, FlamingFistEffect.Cooking[]> cooking = new HashMap<>();

   private FlamingFistEffect(String key, JsonFields f) {
      super(key);
      this.fireSeconds = f.integer("fire_seconds", 4, 1, 60);
      this.cookTicks = f.integer("cook_seconds", 10, 1, 120) * 20;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new FlamingFistEffect(key, Params.fields(key, applications.get(0)));
   }

   @Override
   public void onAttack(EffectContext ctx, ServerPlayer player, Entity target) {
      target.igniteForSeconds(this.fireSeconds);
   }

   @Override
   public void tick(EffectContext ctx) {
      for (ServerPlayer player : ctx.players()) {
         if (player.isAlive() && !player.isSpectator() && player.level() instanceof ServerLevel level) {
            FlamingFistEffect.Cooking[] var8 = this.cooking
               .computeIfAbsent(player.getUUID(), k -> new FlamingFistEffect.Cooking[]{new FlamingFistEffect.Cooking(), new FlamingFistEffect.Cooking()});

            for (int slot = 0; slot < 2; slot++) {
               InteractionHand hand = slot == 0 ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
               this.tickHand(level, player, hand, var8[slot]);
            }
         } else {
            this.cooking.remove(player.getUUID());
         }
      }
   }

   private void tickHand(ServerLevel level, ServerPlayer player, InteractionHand hand, FlamingFistEffect.Cooking state) {
      ItemStack held = player.getItemInHand(hand);
      if (!held.isEmpty() && !smelted(level, held).isEmpty()) {
         if (state.item != held.getItem()) {
            state.item = held.getItem();
            state.ticks = 0;
         }

         state.ticks++;
         Vec3 hold = player.position().add(0.0, 1.0, 0.0).add(player.getLookAngle().scale(0.6));
         if (state.ticks % 4 == 0) {
            level.sendParticles(ParticleTypes.SMOKE, hold.x, hold.y, hold.z, 1, 0.1, 0.1, 0.1, 0.01);
         }

         if (state.ticks % 20 == 0) {
            level.playSound(null, player.blockPosition(), SoundEvents.FIRE_AMBIENT, SoundSource.PLAYERS, 0.6F, 1.2F);
         }

         if (state.ticks >= this.cookTicks) {
            state.ticks = 0;
            this.smelt(level, player, hand, held, hold);
         }
      } else {
         state.item = null;
         state.ticks = 0;
      }
   }

   private static ItemStack smelted(ServerLevel level, ItemStack stack) {
      SingleRecipeInput input = new SingleRecipeInput(stack);
      Optional<RecipeHolder<SmeltingRecipe>> recipe = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level);
      return recipe.isEmpty() ? ItemStack.EMPTY : ((SmeltingRecipe)recipe.get().value()).assemble(input);
   }

   private void smelt(ServerLevel level, ServerPlayer player, InteractionHand hand, ItemStack held, Vec3 at) {
      SingleRecipeInput input = new SingleRecipeInput(held);
      Optional<RecipeHolder<SmeltingRecipe>> recipe = level.recipeAccess().getRecipeFor(RecipeType.SMELTING, input, level);
      if (!recipe.isEmpty()) {
         ItemStack one = ((SmeltingRecipe)recipe.get().value()).assemble(input);
         if (!one.isEmpty()) {
            int count = held.getCount();
            int total = one.getCount() * count;
            float xp = ((SmeltingRecipe)recipe.get().value()).experience() * count;
            ItemStack out = one.copyWithCount(Math.min(total, one.getMaxStackSize()));
            player.setItemInHand(hand, out);
            int left = total - out.getCount();

            while (left > 0) {
               int part = Math.min(left, one.getMaxStackSize());
               player.spawnAtLocation(level, one.copyWithCount(part));
               left -= part;
            }

            left = (int)Math.floor(xp);
            if (player.getRandom().nextFloat() < xp - left) {
               left++;
            }

            if (left > 0) {
               ExperienceOrb.award(level, player.position(), left);
            }

            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 12, 0.2, 0.2, 0.2, 0.02);
            level.playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.8F, 1.0F);
         }
      }
   }

   @Override
   public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
      this.cooking.remove(player.getUUID());
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num(this.cookTicks / 20.0));
   }

   private static final class Cooking {
      Item item;
      int ticks;
   }
}
