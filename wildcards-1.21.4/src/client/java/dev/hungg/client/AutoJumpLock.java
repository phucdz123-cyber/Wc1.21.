package dev.hungg.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;

public final class AutoJumpLock {
   private static final String CARD = "wildcards:auto_jump";
   private static Boolean saved;

   private AutoJumpLock() {
   }

   public static void tick(Minecraft mc) {
      if (mc.options != null) {
         OptionInstance<Boolean> option = mc.options.autoJump();
         if (ClientRun.has("wildcards:auto_jump")) {
            if (saved == null) {
               saved = (Boolean)option.get();
            }

            if (!(Boolean)option.get()) {
               option.set(true);
            }
         } else if (saved != null) {
            option.set(saved);
            saved = null;
         }
      }
   }

   public static boolean holds(Object option) {
      Minecraft mc = Minecraft.getInstance();
      return mc != null && mc.options != null && mc.options.autoJump() == option && ClientRun.has("wildcards:auto_jump");
   }
}
