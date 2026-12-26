/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.ChatFormatting
 *  net.minecraft.network.chat.Component
 *  net.minecraft.server.level.ServerBossEvent
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.BossEvent$BossBarColor
 *  net.minecraft.world.BossEvent$BossBarOverlay
 */
package dev.hungg.trigger;

import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

final class TimerBar {
    private final ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), (Component)Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_6);

    TimerBar() {
    }

    static String time(long ticks) {
        long seconds = (Math.max(0L, ticks) + 19L) / 20L;
        return String.format("%d:%02d", seconds / 60L, seconds % 60L);
    }

    void update(List<ServerPlayer> players, long remaining, long total, boolean enabled) {
        boolean show = enabled && remaining >= 0L && !players.isEmpty();
        this.bar.setVisible(show);
        if (!show) {
            this.bar.removeAllPlayers();
            return;
        }
        for (ServerPlayer p : List.copyOf(this.bar.getPlayers())) {
            if (players.contains(p)) continue;
            this.bar.removePlayer(p);
        }
        for (ServerPlayer p : players) {
            if (this.bar.getPlayers().contains(p)) continue;
            this.bar.addPlayer(p);
        }
        this.bar.setName((Component)Component.translatable((String)"wildcards.timer.bar", (Object[])new Object[]{Component.literal((String)TimerBar.time(remaining)).withStyle(ChatFormatting.GOLD)}).withStyle(ChatFormatting.WHITE));
        this.bar.setProgress(total <= 0L ? 0.0f : Math.max(0.0f, Math.min(1.0f, (float)remaining / (float)total)));
    }

    void clear() {
        this.bar.removeAllPlayers();
    }
}

