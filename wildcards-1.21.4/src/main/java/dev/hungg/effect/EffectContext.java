package dev.hungg.effect;

import dev.hungg.state.RunState;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.WorldClock;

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
      Optional<Holder<WorldClock>> clock = this.server.overworld().dimensionType().defaultClock();
      return clock.isEmpty() ? -1L : Math.floorMod(this.server.clockManager().getInstance(clock.get()).totalTicks(), 24000L);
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
