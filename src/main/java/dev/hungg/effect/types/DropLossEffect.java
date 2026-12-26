/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.storage.loot.LootContext
 *  net.minecraft.world.level.storage.loot.parameters.LootContextParams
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
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class DropLossEffect
extends Effect
implements Hooks.Loot {
    private final double chance;

    private DropLossEffect(String key, double chance) {
        super(key);
        this.chance = chance;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new DropLossEffect(key, Math.min(1.0, Params.sum(key, applications, "chance", 0.0, 1.0)));
    }

    @Override
    public void modifyDrops(EffectContext ctx, LootContext loot, List<ItemStack> drops) {
        if (drops.isEmpty() || !(loot.getOptional(LootContextParams.THIS_ENTITY) instanceof ServerPlayer) || !loot.hasParameter(LootContextParams.BLOCK_STATE)) {
            return;
        }
        if (loot.getRandom().nextDouble() < this.chance) {
            drops.clear();
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.chance));
    }
}

