package dev.hungg.client;

import dev.hungg.Wildcards;
import dev.hungg.network.SandAbilityPayload;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.KeyMapping.Category;

public final class SandKeys {
   private static final Category CATEGORY = Category.register(Wildcards.id("wildcards"));
   public static final KeyMapping SPEW = new KeyMapping("key.wildcards.sand_spew", 27, CATEGORY);
   public static final KeyMapping STORM = new KeyMapping("key.wildcards.sand_storm", 21, CATEGORY);
   public static final KeyMapping BULLET = new KeyMapping("key.wildcards.sand_bullet", 29, CATEGORY);
   public static final KeyMapping[] ALL = new KeyMapping[]{SPEW, STORM, BULLET};

   private SandKeys() {
   }

   public static void register() {
      for (KeyMapping key : ALL) {
         KeyMappingHelper.registerKeyMapping(key);
      }
   }

   public static void tick(Minecraft mc) {
      boolean usable = mc.player != null && mc.gui.screen() == null && ClientRun.has("wildcards:pharaohs_curse");

      for (int ability = 0; ability < ALL.length; ability++) {
         KeyMapping key = ALL[ability];

         while (key.consumeClick()) {
            if (usable) {
               ClientPlayNetworking.send(new SandAbilityPayload(ability));
            }
         }

         if (usable) {
            for (KeyMapping other : mc.options.keyMappings) {
               if (other != key && key.same(other)) {
                  while (other.consumeClick()) {
                  }
               }
            }
         }
      }
   }
}
