/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.component.DataComponents
 *  net.minecraft.network.chat.Component
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.player.Inventory
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

public final class FrenchModeEffect
extends Effect
implements Hooks.Ticking {
    private static final Component BAGUETTE = Component.literal((String)"Baguette");
    private final int checkTicks;

    private FrenchModeEffect(String key, int checkTicks) {
        super(key);
        this.checkTicks = checkTicks;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new FrenchModeEffect(key, f.integer("check_ticks", 5, 1, 200));
    }

    @Override
    public void tick(EffectContext ctx) {
        if (ctx.gameTime() % (long)this.checkTicks != 0L) {
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            if (!player.isAlive() || player.isCreative() || player.isSpectator()) continue;
            Inventory inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); ++slot) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.isEmpty() || !stack.has(DataComponents.FOOD) || FrenchModeEffect.isBaguette(stack)) continue;
                inventory.setItem(slot, FrenchModeEffect.baguette(stack.getCount()));
            }
        }
    }

    private static boolean isBaguette(ItemStack stack) {
        return stack.is((Object)Items.BREAD) && BAGUETTE.equals(stack.get(DataComponents.ITEM_NAME));
    }

    private static ItemStack baguette(int count) {
        ItemStack bread = new ItemStack((ItemLike)Items.BREAD, Math.min(count, 64));
        bread.set(DataComponents.ITEM_NAME, (Object)BAGUETTE);
        return bread;
    }
}

