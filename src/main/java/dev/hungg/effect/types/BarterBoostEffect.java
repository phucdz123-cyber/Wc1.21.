/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.world.entity.monster.piglin.Piglin
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 *  net.minecraft.world.level.storage.loot.LootContext
 *  net.minecraft.world.level.storage.loot.parameters.LootContextParams
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import java.util.List;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class BarterBoostEffect
extends Effect
implements Hooks.Loot {
    private final double multiplier;
    private final double swapChance;

    private BarterBoostEffect(String key, double multiplier, double swapChance) {
        super(key);
        this.multiplier = multiplier;
        this.swapChance = swapChance;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        double base = f.number("base_chance", 0.021321961620469083, 1.0E-4, 0.5);
        double total = 1.0;
        for (JsonObject app : applications) {
            total += Params.fields(key, app).number("multiplier", 4.0, 1.0, 50.0) - 1.0;
        }
        double swap = Math.min(1.0, (total - 1.0) * base / (1.0 - base));
        return new BarterBoostEffect(key, total, swap);
    }

    @Override
    public void modifyDrops(EffectContext ctx, LootContext loot, List<ItemStack> drops) {
        if (!(loot.getOptional(LootContextParams.THIS_ENTITY) instanceof Piglin) || loot.hasParameter(LootContextParams.DAMAGE_SOURCE)) {
            return;
        }
        if (drops.isEmpty() || drops.stream().anyMatch(s -> s.is((Object)Items.ENDER_PEARL))) {
            return;
        }
        if (loot.getRandom().nextDouble() >= this.swapChance) {
            return;
        }
        drops.clear();
        drops.add(new ItemStack((ItemLike)Items.ENDER_PEARL, 2 + loot.getRandom().nextInt(3)));
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.multiplier));
    }
}

