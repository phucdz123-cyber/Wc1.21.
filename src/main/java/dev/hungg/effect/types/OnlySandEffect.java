/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.component.DataComponents
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.tags.ItemTags
 *  net.minecraft.world.item.ItemStack
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;

public final class OnlySandEffect
extends Effect
implements Hooks.UseItem {
    private OnlySandEffect(String key) {
        super(key);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new OnlySandEffect(key);
    }

    @Override
    public boolean allowUse(EffectContext ctx, ServerPlayer player, ItemStack stack) {
        return !stack.has(DataComponents.FOOD) || stack.is(ItemTags.SAND);
    }
}

