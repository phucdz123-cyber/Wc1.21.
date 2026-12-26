package dev.hungg.trigger;

import dev.hungg.Wildcards;
import dev.hungg.achievement.Achievements;
import dev.hungg.config.WildcardsConfig;
import dev.hungg.core.CardPool;
import dev.hungg.data.ContentPool;
import dev.hungg.data.WildcardsData;
import dev.hungg.effect.EffectManager;
import dev.hungg.network.PickNetwork;
import dev.hungg.network.PickText;
import dev.hungg.state.RunState;
import dev.hungg.state.WildcardsWorldState;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AfterDeath;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AllowDamage;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStarted;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.ServerStopping;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.EndTick;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.After;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.EnderChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces.PortalRoom;

public final class Triggers {
   private static volatile Triggers current;
   public static final Triggers.PickGate DEFAULT_GATE = players -> !players.isEmpty() && players.stream().allMatch(p -> p.isAlive() && !p.isDeadOrDying());
   private static final String DIAMOND_ADVANCEMENT = "minecraft:story/mine_diamond";
   private final MinecraftServer server;
   private final PickEngine engine;
   private final TimerBar timerBar = new TimerBar();
   private Triggers.PickGate gate = players -> DEFAULT_GATE.canOpen(players) && !PickNetwork.anyBlocked(players);

   private Triggers(MinecraftServer server) {
      this.server = server;
      RunState run = WildcardsWorldState.get(server).run();
      this.engine = new PickEngine(run, Triggers::effectiveConfig, () -> livePool(run), () -> server.overworld().getSeed(), new PickNetwork(server));
   }

   public static Triggers current() {
      return current;
   }

   public CardPool pool() {
      return livePool(this.engine.run());
   }

   public MinecraftServer server() {
      return this.server;
   }

   public PickEngine engine() {
      return this.engine;
   }

   public void setGate(Triggers.PickGate gate) {
      this.gate = gate;
   }

   public static WildcardsConfig effectiveConfig() {
      EffectManager manager = EffectManager.current();
      return manager == null ? WildcardsData.config() : WildcardsData.config().adjusted(manager.systemAdjust());
   }

   private static ContentPool livePool(RunState run) {
      WildcardsConfig c = WildcardsData.config();
      return new ContentPool(WildcardsData.content(), c.disabledModifiers(), c.disabledCategories(), run.takenIds(), tag -> needsMet(run, tag));
   }

   static boolean needsMet(RunState run, String tag) {
      if (!tag.startsWith("needs_dimension:")) {
         return true;
      }

      return switch (tag.substring("needs_dimension:".length())) {
         case "the_end" -> run.milestones().contains("enter_end");
         case "the_nether" -> run.milestones().contains("enter_nether");
         default -> true;
      };
   }

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register((ServerStarted)server -> current = new Triggers(server));
      ServerLifecycleEvents.SERVER_STOPPING.register((ServerStopping)server -> {
         if (current != null) {
            current.timerBar.clear();
         }

         current = null;
      });
      ServerTickEvents.END_SERVER_TICK.register((EndTick)server -> {
         Triggers t = current;
         if (t != null) {
            t.tick();
         }
      });
      PlayerBlockBreakEvents.AFTER.register((After)(level, player, pos, state, blockEntity) -> {
         if (player instanceof ServerPlayer sp) {
            action("block_break", sp);
         }
      });
      ServerLivingEntityEvents.ALLOW_DAMAGE.register((AllowDamage)(entity, source, amount) -> {
         Triggers t = current;
         return !(entity instanceof ServerPlayer) || t == null || !t.voteOpen();
      });
      ServerLivingEntityEvents.AFTER_DEATH.register((AfterDeath)(entity, source) -> {
         Triggers t = current;
         if (t != null) {
            if (source.getEntity() instanceof ServerPlayer killer && entity instanceof Mob) {
               action("mob_kill", killer);
            }

            if (entity instanceof EnderDragon) {
               t.engine.run().setRunCompleted(true);
            }
         }
      });
      UseBlockCallback.EVENT.register((UseBlockCallback)(player, level, hand, hit) -> {
         if (!level.isClientSide() && hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer && !player.isSpectator()) {
            Block block = level.getBlockState(hit.getBlockPos()).getBlock();
            if (block instanceof ChestBlock || block instanceof BarrelBlock || block instanceof ShulkerBoxBlock || block instanceof EnderChestBlock) {
               action("open_chest", (ServerPlayer)player);
            }

            return InteractionResult.PASS;
         } else {
            return InteractionResult.PASS;
         }
      });
   }

   public static void onTrade(Object tradingPlayer) {
      if (tradingPlayer instanceof ServerPlayer sp) {
         action("villager_trade", sp);
      }
   }

   public static void onAdvancement(ServerPlayer player, AdvancementHolder holder) {
      Triggers t = current;
      if (t != null) {
         if (holder.id().toString().equals("minecraft:story/mine_diamond")) {
            t.engine.reachMilestone("first_diamond");
         }

         if (!holder.id().getNamespace().equals("wildcards") && holder.value().display().map(d -> d.showToast()).orElse(false)) {
            action("advancement", player);
         }
      }
   }

   private static void action(String name, ServerPlayer player) {
      Triggers t = current;
      if (t != null) {
         if (t.engine.triggerAction(name, () -> ThreadLocalRandom.current().nextDouble())) {
            t.server.getPlayerList().broadcastSystemMessage(PickText.actionMessage(player.getDisplayName(), name), false);
            if (name.equals("block_break")) {
               Achievements.award(player, "weird_ore");
            }
         }
      }
   }

   private void tick() {
      List<ServerPlayer> players = this.server.getPlayerList().getPlayers();
      WildcardsConfig c = WildcardsData.config();
      Set<UUID> online = new HashSet<>();

      for (ServerPlayer p : players) {
         online.add(p.getUUID());
      }

      this.engine.tick(new PickEngine.Env(!players.isEmpty(), this.gate.canOpen(players), intervalMultiplier(players, c), this.votingMode(players), online));
      long remaining = this.engine.run().intervalTicksRemaining();
      this.timerBar.update(players, remaining, Math.max(this.engine.intervalTotalTicks(), remaining), this.timerBarOn());
      long time = this.server.getTickCount();
      if (this.engine.voteActive() && time % 20L == 0L) {
         PickNetwork.sendVotes();
      }

      if (time % 10L == 0L) {
         this.pollDimensions(players);
      }

      if (time % 20L == 0L) {
         this.pollStructures(players);
         this.pollRunCompletion(players);
      }
   }

   private boolean votingMode(List<ServerPlayer> players) {
      return this.server.isDedicatedServer() || this.server.isPublished() || players.size() > 1;
   }

   public boolean timerBarOn() {
      return this.engine.run().scalingCounter("ui/timer_bar_off") == 0L;
   }

   public void setTimerBar(boolean on) {
      this.engine.run().setScalingCounter("ui/timer_bar_off", on ? 0L : 1L);
   }

   public boolean voteOpen() {
      return this.engine.voteActive();
   }

   public static double intervalMultiplier(List<ServerPlayer> players, WildcardsConfig c) {
      double best = 1.0;

      for (ServerPlayer p : players) {
         if (p.level().dimension() == Level.END) {
            best = Math.max(best, c.endIntervalMultiplier());
         } else if (p.level().dimension() == Level.NETHER) {
            best = Math.max(best, c.netherIntervalMultiplier());
         }
      }

      return best;
   }

   private void pollDimensions(List<ServerPlayer> players) {
      for (ServerPlayer p : players) {
         if (p.level().dimension() == Level.NETHER) {
            this.engine.reachMilestone("enter_nether");
         } else if (p.level().dimension() == Level.END) {
            this.engine.reachMilestone("enter_end");
         }
      }
   }

   private void pollStructures(List<ServerPlayer> players) {
      RunState run = this.engine.run();
      boolean needFortress = !run.milestones().contains("enter_fortress_or_bastion");
      boolean needStronghold = !run.milestones().contains("enter_stronghold_portal_room");
      if (needFortress || needStronghold) {
         for (ServerPlayer p : players) {
            ServerLevel level = p.level();
            BlockPos pos = p.blockPosition();

            try {
               if (needFortress && level.dimension() == Level.NETHER) {
                  StructureStart start = level.structureManager()
                     .getStructureWithPieceAt(pos, holder -> holder.is(BuiltinStructures.FORTRESS) || holder.is(BuiltinStructures.BASTION_REMNANT));
                  if (start.isValid()) {
                     this.engine.reachMilestone("enter_fortress_or_bastion");
                  }
               }

               if (needStronghold && level.dimension() == Level.OVERWORLD && inStrongholdPortalRoom(level, pos)) {
                  this.engine.reachMilestone("enter_stronghold_portal_room");
               }
            } catch (RuntimeException e) {
               Wildcards.LOGGER.warn("Structure check failed for {}: {}", p.getName().getString(), e.toString());
            }
         }
      }
   }

   static boolean inStrongholdPortalRoom(ServerLevel level, BlockPos pos) {
      StructureStart start = level.structureManager().getStructureWithPieceAt(pos, holder -> holder.is(BuiltinStructures.STRONGHOLD));
      if (!start.isValid()) {
         return false;
      }

      for (StructurePiece piece : start.getPieces()) {
         if (piece instanceof PortalRoom && piece.getBoundingBox().isInside(pos)) {
            return true;
         }
      }

      return false;
   }

   private void pollRunCompletion(List<ServerPlayer> players) {
      RunState run = this.engine.run();
      if (run.runCompleted()) {
         for (ServerPlayer p : players) {
            if (p.level().dimension() == Level.OVERWORLD && p.seenCredits && !p.wonGame && run.markCongratulated(p.getStringUUID())) {
               RunCompletion.celebrate(p);
            }
         }
      }
   }

   @FunctionalInterface
   public interface PickGate {
      boolean canOpen(List<ServerPlayer> var1);
   }
}
