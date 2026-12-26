package dev.hungg.effect;

import java.util.List;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents.ModifyCallback;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Consumable;

public final class SandItems {
   private SandItems() {
   }

   public static void register() {
      DefaultItemComponentEvents.MODIFY
         .register(
            (ModifyCallback)context -> {
               for (Item sand : List.of(Items.SAND, Items.RED_SAND)) {
                  context.modify(
                     sand,
                     builder -> builder.set(DataComponents.FOOD, new FoodProperties(1, 1.0F, true))
                        .set(
                           DataComponents.CONSUMABLE,
                           Consumable.builder().consumeSeconds(0.5F).animation(ItemUseAnimation.EAT).sound(Holder.direct(SoundEvents.SAND_BREAK)).build()
                        )
                  );
               }
            }
         );
   }
}
