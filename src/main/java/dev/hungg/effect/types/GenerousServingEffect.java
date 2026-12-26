/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.component.DataComponents
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.item.ItemStack
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class GenerousServingEffect
extends Effect
implements Hooks.FoodEaten {
    private final double chance;

    private GenerousServingEffect(String key, double chance) {
        super(key);
        this.chance = chance;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new GenerousServingEffect(key, Math.min(1.0, Params.sum(key, applications, "chance", 0.0, 1.0)));
    }

    @Override
    public void onFoodEaten(EffectContext ctx, ServerPlayer player, ItemStack food) {
        if (food.isEmpty() || food.has(DataComponents.USE_REMAINDER) || player.getRandom().nextDouble() >= this.chance) {
            return;
        }
        ItemStack back = food.copyWithCount(1);
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (!ItemStack.isSameItemSameComponents((ItemStack)held, (ItemStack)back) || held.getCount() >= held.getMaxStackSize()) continue;
            held.grow(1);
            return;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            if (!player.getItemInHand(hand).isEmpty()) continue;
            player.setItemInHand(hand, back);
            return;
        }
        if (!player.getInventory().add(back)) {
            player.spawnAtLocation(player.level(), back);
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.chance));
    }
}

