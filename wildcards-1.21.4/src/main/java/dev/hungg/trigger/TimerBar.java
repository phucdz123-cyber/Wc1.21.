package dev.hungg.trigger;

import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;

final class TimerBar {
   private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossBarColor.YELLOW, BossBarOverlay.NOTCHED_6);

   static String time(long ticks) {
      long seconds = (Math.max(0L, ticks) + 19L) / 20L;
      return String.format("%d:%02d", seconds / 60L, seconds % 60L);
   }

   void update(List<ServerPlayer> players, long remaining, long total, boolean enabled) {
      boolean show = enabled && remaining >= 0L && !players.isEmpty();
      this.bar.setVisible(show);
      if (!show) {
         this.bar.removeAllPlayers();
      } else {
         for (ServerPlayer p : List.copyOf(this.bar.getPlayers())) {
            if (!players.contains(p)) {
               this.bar.removePlayer(p);
            }
         }

         for (ServerPlayer p : players) {
            if (!this.bar.getPlayers().contains(p)) {
               this.bar.addPlayer(p);
            }
         }

         this.bar
            .setName(
               Component.translatable("wildcards.timer.bar", new Object[]{Component.literal(time(remaining)).withStyle(ChatFormatting.GOLD)})
                  .withStyle(ChatFormatting.WHITE)
            );
         this.bar.setProgress(total <= 0L ? 0.0F : Math.max(0.0F, Math.min(1.0F, (float)remaining / (float)total)));
      }
   }

   void clear() {
      this.bar.removeAllPlayers();
   }
}
