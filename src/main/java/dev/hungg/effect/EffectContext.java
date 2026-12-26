/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.Holder
 *  net.minecraft.server.MinecraftServer
 *  net.minecraft.server.level.ServerPlayer
 */
package dev.hungg.effect;

import dev.hungg.state.RunState;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class EffectContext {
    private final MinecraftServer server;
    private final RunState run;
    private final Predicate<String> flags;
    private final Runnable rebuild;

    public EffectContext(MinecraftServer server, RunState run, Predicate<String> flags, Runnable rebuild) {
        this.server = server;
        this.run = run;
        this.flags = flags;
        this.rebuild = rebuild;
    }

    public RunState run() {
        return this.run;
    }

    public void rebuild() {
        this.rebuild.run();
    }

    public void addRerolls(int amount) {
        this.run.setRerollPool(this.run.rerollPool() + amount);
    }

    public boolean hasFlag(String flag) {
        return this.flags.test(flag);
    }

    public MinecraftServer server() {
        return this.server;
    }

    public List<ServerPlayer> players() {
        return this.server.getPlayerList().getPlayers();
    }

    public long gameTime() {
        return this.server.overworld().getGameTime();
    }

    public long timeOfDay() {
        Optional clock = this.server.overworld().dimensionType().defaultClock();
        if (clock.isEmpty()) {
            return -1L;
        }
        return Math.floorMod(this.server.clockManager().getInstance((Holder)clock.get()).totalTicks(), 24000L);
    }

    public long counter(String key) {
        return this.run.scalingCounter(key);
    }

    public void setCounter(String key, long value) {
        if (this.run.scalingCounter(key) != value) {
            this.run.setScalingCounter(key, value);
        }
    }
}

