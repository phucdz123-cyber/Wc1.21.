/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents
 *  net.minecraft.core.Holder
 *  net.minecraft.core.component.DataComponents
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.world.food.FoodProperties
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemUseAnimation
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.item.component.Consumable
 */
package dev.hungg.effect;

import java.util.List;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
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
        DefaultItemComponentEvents.MODIFY.register(context -> {
            for (Item sand : List.of(Items.SAND, Items.RED_SAND)) {
                context.modify(sand, builder -> builder.set(DataComponents.FOOD, (Object)new FoodProperties(1, 1.0f, true)).set(DataComponents.CONSUMABLE, (Object)Consumable.builder().consumeSeconds(0.5f).animation(ItemUseAnimation.EAT).sound(Holder.direct((Object)SoundEvents.SAND_BREAK)).build()));
            }
        });
    }
}

