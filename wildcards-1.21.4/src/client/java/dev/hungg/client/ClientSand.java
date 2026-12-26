package dev.hungg.client;

import dev.hungg.network.SandStatePayload;
import net.minecraft.util.Util;

public final class ClientSand {
   private static boolean active;
   private static int sand;
   private static final int[] COST = new int[3];
   private static final long[] COOLDOWN_END = new long[3];
   private static final int[] COOLDOWN_TOTAL_MS = new int[3];
   private static int charging = -1;
   private static long chargeEnd;
   private static int chargeTotalMs;

   private ClientSand() {
   }

   public static void set(SandStatePayload p) {
      long now = Util.getMillis();
      active = p.active();
      sand = p.sand();

      for (int i = 0; i < 3; i++) {
         COST[i] = p.costs()[i];
         COOLDOWN_END[i] = now + p.cooldownLeft()[i] * 50L;
         COOLDOWN_TOTAL_MS[i] = p.cooldownTotal()[i] * 50;
      }

      charging = p.charging();
      chargeEnd = now + p.chargeLeft() * 50L;
      chargeTotalMs = p.chargeTotal() * 50;
   }

   public static void reset() {
      active = false;
      sand = 0;
      charging = -1;
   }

   public static boolean active() {
      return active;
   }

   public static int sand() {
      return sand;
   }

   public static int cost(int ability) {
      return COST[ability];
   }

   public static int charging() {
      return charging >= 0 && chargeEnd > Util.getMillis() ? charging : -1;
   }

   public static int chargeSeconds() {
      return seconds(chargeEnd);
   }

   public static float cooldownShare(int ability) {
      return COOLDOWN_TOTAL_MS[ability] <= 0
         ? 0.0F
         : Math.max(0.0F, Math.min(1.0F, (float)(COOLDOWN_END[ability] - Util.getMillis()) / COOLDOWN_TOTAL_MS[ability]));
   }

   public static int cooldownSeconds(int ability) {
      return seconds(COOLDOWN_END[ability]);
   }

   private static int seconds(long end) {
      return (int)Math.ceil(Math.max(0L, end - Util.getMillis()) / 1000.0);
   }
}
