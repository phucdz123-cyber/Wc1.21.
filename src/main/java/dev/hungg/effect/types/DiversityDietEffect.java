/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.item.Item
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class DiversityDietEffect
extends Effect
implements Hooks.EatScale {
    private final double scale;
    private final Map<UUID, Item> last = new HashMap<UUID, Item>();

    private DiversityDietEffect(String key, double scale) {
        super(key);
        this.scale = scale;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new DiversityDietEffect(key, Params.fields(key, applications.get(0)).number("scale", 0.5, 0.0, 1.0));
    }

    @Override
    public double eatScale(EffectContext ctx, ServerPlayer player, ItemStack food) {
        Item before = this.last.put(player.getUUID(), food.getItem());
        return before == food.getItem() ? this.scale : 1.0;
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        this.last.remove(player.getUUID());
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(1.0 - this.scale));
    }
}

