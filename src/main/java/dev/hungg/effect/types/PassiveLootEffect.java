/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.animal.Animal
 *  net.minecraft.world.entity.monster.Enemy
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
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
import dev.hungg.effect.types.TheHorseEffect;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class PassiveLootEffect
extends Effect
implements Hooks.Loot {
    private static List<Item> loot;
    private static List<Item> ores;
    private final int count;
    private final double oreChance;

    private static List<Item> loot() {
        if (loot == null) {
            loot = List.of(Items.ROTTEN_FLESH, Items.BONE, Items.ARROW, Items.STRING, Items.SPIDER_EYE, Items.GUNPOWDER, Items.SLIME_BALL, Items.REDSTONE, Items.GLOWSTONE_DUST, Items.IRON_NUGGET);
        }
        return loot;
    }

    private static List<Item> ores() {
        if (ores == null) {
            ores = List.of(Items.COAL, Items.RAW_COPPER, Items.RAW_IRON, Items.RAW_GOLD, Items.LAPIS_LAZULI, Items.REDSTONE, Items.DIAMOND, Items.EMERALD);
        }
        return ores;
    }

    private PassiveLootEffect(String key, int count, double oreChance) {
        super(key);
        this.count = count;
        this.oreChance = oreChance;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new PassiveLootEffect(key, (int)Math.round(Params.sum(key, applications, "count", 1.0, 0.0, 20.0)), Math.min(1.0, Params.sum(key, applications, "ore_chance", 0.0, 0.0, 1.0)));
    }

    @Override
    public void modifyDrops(EffectContext ctx, LootContext loot, List<ItemStack> drops) {
        Animal animal;
        Object object = loot.getOptional(LootContextParams.THIS_ENTITY);
        if (!(object instanceof Animal) || (animal = (Animal)object) instanceof Enemy || TheHorseEffect.isTheHorse((Entity)animal) || !loot.hasParameter(LootContextParams.LAST_DAMAGE_PLAYER)) {
            return;
        }
        for (int i = 0; i < this.count; ++i) {
            drops.add(new ItemStack((ItemLike)PassiveLootEffect.loot().get(loot.getRandom().nextInt(PassiveLootEffect.loot().size()))));
        }
        if (this.oreChance > 0.0 && loot.getRandom().nextDouble() < this.oreChance) {
            drops.add(new ItemStack((ItemLike)PassiveLootEffect.ores().get(loot.getRandom().nextInt(PassiveLootEffect.ores().size()))));
        }
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num(this.count));
    }
}

