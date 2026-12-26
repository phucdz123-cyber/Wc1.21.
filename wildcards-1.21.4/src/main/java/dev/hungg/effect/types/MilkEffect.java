package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.cow.AbstractCow;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;

public final class MilkEffect extends Effect implements Hooks.UseEntity {
   private MilkEffect(String key) {
      super(key);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new MilkEffect(key);
   }

   @Override
   public boolean useOnEntity(EffectContext ctx, ServerPlayer player, InteractionHand hand, Entity target) {
      ItemStack held = player.getItemInHand(hand);
      if (!(held.is(Items.BUCKET) && target instanceof LivingEntity living) || !living.isAlive() || living instanceof ArmorStand) {
         return false;
      } else if (!(living instanceof AbstractCow) && !(living instanceof Goat)) {
         player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(Items.MILK_BUCKET)));
         player.level().playSound(null, living.blockPosition(), SoundEvents.COW_MILK, SoundSource.NEUTRAL, 1.0F, 1.0F);
         return true;
      } else {
         return false;
      }
   }
}
