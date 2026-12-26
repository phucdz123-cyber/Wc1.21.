/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents
 *  net.minecraft.core.component.DataComponents
 *  net.minecraft.core.registries.Registries
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.tags.DamageTypeTags
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.item.component.BlocksAttacks
 *  net.minecraft.world.item.component.BlocksAttacks$DamageReduction
 *  net.minecraft.world.item.component.BlocksAttacks$ItemDamageFunction
 *  net.minecraft.world.item.component.UseEffects
 */
package dev.hungg.effect;

import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.item.component.UseEffects;

public final class SwordBlocking {
    private SwordBlocking() {
    }

    public static void register() {
        DefaultItemComponentEvents.MODIFY.register(context -> context.modify(List.of(Items.WOODEN_SWORD, Items.STONE_SWORD, Items.COPPER_SWORD, Items.IRON_SWORD, Items.GOLDEN_SWORD, Items.DIAMOND_SWORD, Items.NETHERITE_SWORD), (builder, lookup, item) -> builder.set(DataComponents.BLOCKS_ATTACKS, (Object)new BlocksAttacks(0.0f, 0.0f, List.of(new BlocksAttacks.DamageReduction(90.0f, Optional.empty(), 0.0f, 0.25f)), new BlocksAttacks.ItemDamageFunction(Float.MAX_VALUE, 0.0f, 0.0f), Optional.of(lookup.lookupOrThrow(Registries.DAMAGE_TYPE).getOrThrow(DamageTypeTags.BYPASSES_SHIELD)), Optional.of(SoundEvents.SHIELD_BLOCK), Optional.empty())).set(DataComponents.USE_EFFECTS, (Object)UseEffects.DEFAULT)));
    }
}

