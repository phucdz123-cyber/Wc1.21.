package dev.hungg.client.ui;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CategoryIcons {
   private static final Map<String, ItemStack> CACHE = new HashMap<>();

   private CategoryIcons() {
   }

   public static ItemStack of(String category) {
      return CACHE.computeIfAbsent(category, c -> {
         ItemStack var10000 = new ItemStack;

         var10000./* $VF: Unable to resugar constructor */<init>(switch (c) {
            case "combat" -> Items.IRON_SWORD;
            case "environment" -> Items.GRASS_BLOCK;
            case "cursed" -> Items.SKELETON_SKULL;
            case "chaos" -> Items.TNT;
            case "challenge" -> Items.DRAGON_HEAD;
            case "movement" -> Items.LEATHER_BOOTS;
            case "survival" -> Items.COOKED_BEEF;
            case "system" -> Items.COMPARATOR;
            default -> Items.PAPER;
         });
         return var10000;
      });
   }
}
