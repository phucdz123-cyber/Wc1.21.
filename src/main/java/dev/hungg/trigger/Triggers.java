/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
 *  net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents
 *  net.fabricmc.fabric.api.event.player.UseBlockCallback
 *  net.minecraft.advancements.AdvancementHolder
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Vec3i
 *  net.minecraft.server.MinecraftServer
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.InteractionResult
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.boss.enderdragon.EnderDragon
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.block.BarrelBlock
 *  net.minecraft.world.level.block.Block
 *  net.minecraft.world.level.block.ChestBlock
 *  net.minecraft.world.level.block.EnderChestBlock
 *  net.minecraft.world.level.block.ShulkerBoxBlock
 *  net.minecraft.world.level.levelgen.structure.BuiltinStructures
 *  net.minecraft.world.level.levelgen.structure.StructurePiece
 *  net.minecraft.world.level.levelgen.structure.StructureStart
 *  net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces$PortalRoom
 */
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
import dev.hungg.trigger.PickEngine;
import dev.hungg.trigger.RunCompletion;
import dev.hungg.trigger.TimerBar;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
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
import net.minecraft.world.level.levelgen.structure.structures.StrongholdPieces;

public final class Triggers {
    private static volatile Triggers current;
    public static final PickGate DEFAULT_GATE;
    private static final String DIAMOND_ADVANCEMENT = "minecraft:story/mine_diamond";
    private final MinecraftServer server;
    private final PickEngine engine;
    private final TimerBar timerBar = new TimerBar();
    private PickGate gate = players -> DEFAULT_GATE.canOpen(players) && !PickNetwork.anyBlocked(players);

    private Triggers(MinecraftServer server) {
        this.server = server;
        RunState run = WildcardsWorldState.get(server).run();
        this.engine = new PickEngine(run, Triggers::effectiveConfig, () -> Triggers.livePool(run), () -> server.overworld().getSeed(), new PickNetwork(server));
    }

    public static Triggers current() {
        return current;
    }

    public CardPool pool() {
        return Triggers.livePool(this.engine.run());
    }

    public MinecraftServer server() {
        return this.server;
    }

    public PickEngine engine() {
        return this.engine;
    }

    public void setGate(PickGate gate) {
        this.gate = gate;
    }

    public static WildcardsConfig effectiveConfig() {
        EffectManager manager = EffectManager.current();
        return manager == null ? WildcardsData.config() : WildcardsData.config().adjusted(manager.systemAdjust());
    }

    private static ContentPool livePool(RunState run) {
        WildcardsConfig c = WildcardsData.config();
        return new ContentPool(WildcardsData.content(), c.disabledModifiers(), c.disabledCategories(), run.takenIds(), tag -> Triggers.needsMet(run, tag));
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
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            current = new Triggers(server);
        });
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            if (current != null) {
                Triggers.current.timerBar.clear();
            }
            current = null;
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            Triggers t = current;
            if (t != null) {
                t.tick();
            }
        });
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, blockEntity) -> {
            if (player instanceof ServerPlayer) {
                ServerPlayer sp = (ServerPlayer)player;
                Triggers.action("block_break", sp);
            }
        });
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
            Triggers t = current;
            return !(entity instanceof ServerPlayer) || t == null || !t.voteOpen();
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            Triggers t = current;
            if (t == null) {
                return;
            }
            Entity patt0$temp = source.getEntity();
            if (patt0$temp instanceof ServerPlayer) {
                ServerPlayer killer = (ServerPlayer)patt0$temp;
                if (entity instanceof Mob) {
                    Triggers.action("mob_kill", killer);
                }
            }
            if (entity instanceof EnderDragon) {
                t.engine.run().setRunCompleted(true);
            }
        });
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer) || player.isSpectator()) {
                return InteractionResult.PASS;
            }
            Block block = level.getBlockState(hit.getBlockPos()).getBlock();
            if (block instanceof ChestBlock || block instanceof BarrelBlock || block instanceof ShulkerBoxBlock || block instanceof EnderChestBlock) {
                Triggers.action("open_chest", (ServerPlayer)player);
            }
            return InteractionResult.PASS;
        });
    }

    public static void onTrade(Object tradingPlayer) {
        if (tradingPlayer instanceof ServerPlayer) {
            ServerPlayer sp = (ServerPlayer)tradingPlayer;
            Triggers.action("villager_trade", sp);
        }
    }

    public static void onAdvancement(ServerPlayer player, AdvancementHolder holder) {
        Triggers t = current;
        if (t == null) {
            return;
        }
        if (holder.id().toString().equals(DIAMOND_ADVANCEMENT)) {
            t.engine.reachMilestone("first_diamond");
        }
        if (!holder.id().getNamespace().equals("wildcards") && holder.value().display().map(d -> d.showToast()).orElse(false).booleanValue()) {
            Triggers.action("advancement", player);
        }
    }

    private static void action(String name, ServerPlayer player) {
        Triggers t = current;
        if (t == null) {
            return;
        }
        if (t.engine.triggerAction(name, () -> ThreadLocalRandom.current().nextDouble())) {
            t.server.getPlayerList().broadcastSystemMessage(PickText.actionMessage(player.getDisplayName(), name), false);
            if (name.equals("block_break")) {
                Achievements.award(player, "weird_ore");
            }
        }
    }

    private void tick() {
        List players = this.server.getPlayerList().getPlayers();
        WildcardsConfig c = WildcardsData.config();
        HashSet<UUID> online = new HashSet<UUID>();
        for (ServerPlayer p : players) {
            online.add(p.getUUID());
        }
        this.engine.tick(new PickEngine.Env(!players.isEmpty(), this.gate.canOpen(players), Triggers.intervalMultiplier(players, c), this.votingMode(players), online));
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
                continue;
            }
            if (p.level().dimension() != Level.NETHER) continue;
            best = Math.max(best, c.netherIntervalMultiplier());
        }
        return best;
    }

    private void pollDimensions(List<ServerPlayer> players) {
        for (ServerPlayer p : players) {
            if (p.level().dimension() == Level.NETHER) {
                this.engine.reachMilestone("enter_nether");
                continue;
            }
            if (p.level().dimension() != Level.END) continue;
            this.engine.reachMilestone("enter_end");
        }
    }

    private void pollStructures(List<ServerPlayer> players) {
        boolean needStronghold;
        RunState run = this.engine.run();
        boolean needFortress = !run.milestones().contains("enter_fortress_or_bastion");
        boolean bl = needStronghold = !run.milestones().contains("enter_stronghold_portal_room");
        if (!needFortress && !needStronghold) {
            return;
        }
        for (ServerPlayer p : players) {
            ServerLevel level = p.level();
            BlockPos pos = p.blockPosition();
            try {
                StructureStart start;
                if (needFortress && level.dimension() == Level.NETHER && (start = level.structureManager().getStructureWithPieceAt(pos, holder -> holder.is(BuiltinStructures.FORTRESS) || holder.is(BuiltinStructures.BASTION_REMNANT))).isValid()) {
                    this.engine.reachMilestone("enter_fortress_or_bastion");
                }
                if (!needStronghold || level.dimension() != Level.OVERWORLD || !Triggers.inStrongholdPortalRoom(level, pos)) continue;
                this.engine.reachMilestone("enter_stronghold_portal_room");
            }
            catch (RuntimeException e) {
                Wildcards.LOGGER.warn("Structure check failed for {}: {}", (Object)p.getName().getString(), (Object)e.toString());
            }
        }
    }

    static boolean inStrongholdPortalRoom(ServerLevel level, BlockPos pos) {
        StructureStart start = level.structureManager().getStructureWithPieceAt(pos, holder -> holder.is(BuiltinStructures.STRONGHOLD));
        if (!start.isValid()) {
            return false;
        }
        for (StructurePiece piece : start.getPieces()) {
            if (!(piece instanceof StrongholdPieces.PortalRoom) || !piece.getBoundingBox().isInside((Vec3i)pos)) continue;
            return true;
        }
        return false;
    }

    private void pollRunCompletion(List<ServerPlayer> players) {
        RunState run = this.engine.run();
        if (!run.runCompleted()) {
            return;
        }
        for (ServerPlayer p : players) {
            if (p.level().dimension() != Level.OVERWORLD || !p.seenCredits || p.wonGame || !run.markCongratulated(p.getStringUUID())) continue;
            RunCompletion.celebrate(p);
        }
    }

    static {
        DEFAULT_GATE = players -> !players.isEmpty() && players.stream().allMatch(p -> p.isAlive() && !p.isDeadOrDying());
    }

    @FunctionalInterface
    public static interface PickGate {
        public boolean canOpen(List<ServerPlayer> var1);
    }
}

