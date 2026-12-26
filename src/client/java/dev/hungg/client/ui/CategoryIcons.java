/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 */
package dev.hungg.client.ui;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;

public final class CategoryIcons {
    private static final Map<String, ItemStack> CACHE = new HashMap<String, ItemStack>();

    private CategoryIcons() {
    }

    public static ItemStack of(String category) {
        return CACHE.computeIfAbsent(category, c -> new ItemStack((ItemLike)(switch (c) {
            case "combat" -> Items.IRON_SWORD;
            case "environment" -> Items.GRASS_BLOCK;
            case "cursed" -> Items.SKELETON_SKULL;
            case "chaos" -> Items.TNT;
            case "challenge" -> Items.DRAGON_HEAD;
            case "movement" -> Items.LEATHER_BOOTS;
            case "survival" -> Items.COOKED_BEEF;
            case "system" -> Items.COMPARATOR;
            default -> Items.PAPER;
        })));
    }
}

