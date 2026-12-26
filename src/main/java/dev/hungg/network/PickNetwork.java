/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents
 *  net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
 *  net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
 *  net.minecraft.ChatFormatting
 *  net.minecraft.core.Holder
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.common.custom.CustomPacketPayload
 *  net.minecraft.network.protocol.game.ClientboundSoundPacket
 *  net.minecraft.server.MinecraftServer
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 */
package dev.hungg.network;

import dev.hungg.Wildcards;
import dev.hungg.achievement.Achievements;
import dev.hungg.core.Card;
import dev.hungg.data.WildcardsData;
import dev.hungg.effect.EffectHooks;
import dev.hungg.effect.EffectManager;
import dev.hungg.effect.WorldCurse;
import dev.hungg.effect.types.PharaohSandEffect;
import dev.hungg.network.CardView;
import dev.hungg.network.ChoosePayload;
import dev.hungg.network.PickStatePayload;
import dev.hungg.network.PickText;
import dev.hungg.network.RequestSyncPayload;
import dev.hungg.network.RerollPayload;
import dev.hungg.network.RevealPayload;
import dev.hungg.network.RunSyncPayload;
import dev.hungg.network.SandAbilityPayload;
import dev.hungg.network.SandStatePayload;
import dev.hungg.network.ScreenStatePayload;
import dev.hungg.network.Views;
import dev.hungg.network.VoteStatePayload;
import dev.hungg.state.RunState;
import dev.hungg.trigger.PickEngine;
import dev.hungg.trigger.Triggers;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class PickNetwork
implements PickEngine.Listener {
    private static final Map<UUID, Boolean> BLOCKED = new ConcurrentHashMap<UUID, Boolean>();
    private final MinecraftServer server;

    public PickNetwork(MinecraftServer server) {
        this.server = server;
    }

    public static void register() {
        PayloadTypeRegistry.clientboundPlay().register(PickStatePayload.TYPE, PickStatePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(RunSyncPayload.TYPE, RunSyncPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(VoteStatePayload.TYPE, VoteStatePayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(RevealPayload.TYPE, RevealPayload.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(SandStatePayload.TYPE, SandStatePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(SandAbilityPayload.TYPE, SandAbilityPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ChoosePayload.TYPE, ChoosePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(RerollPayload.TYPE, RerollPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(ScreenStatePayload.TYPE, ScreenStatePayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(RequestSyncPayload.TYPE, RequestSyncPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(ChoosePayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> {
            PickEngine engine = PickNetwork.engine();
            if (engine != null && PickNetwork.matches(engine, payload.pickIndex())) {
                PickNetwork.vote(engine, ctx.player(), payload.slot());
            }
        }));
        ServerPlayNetworking.registerGlobalReceiver(RerollPayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> {
            PickEngine engine = PickNetwork.engine();
            if (engine != null && PickNetwork.matches(engine, payload.pickIndex())) {
                engine.reroll(payload.slot());
            }
        }));
        ServerPlayNetworking.registerGlobalReceiver(SandAbilityPayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> {
            String[] actions = PharaohSandEffect.ACTIONS;
            if (payload.ability() >= 0 && payload.ability() < actions.length) {
                EffectHooks.clientAction(ctx.player(), actions[payload.ability()]);
            }
        }));
        ServerPlayNetworking.registerGlobalReceiver(ScreenStatePayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> BLOCKED.put(ctx.player().getUUID(), payload.blocked())));
        ServerPlayNetworking.registerGlobalReceiver(RequestSyncPayload.TYPE, (payload, ctx) -> ctx.server().execute(() -> PickNetwork.sendSync(ctx.player())));
        ServerPlayerEvents.JOIN.register(PickNetwork::onJoin);
        ServerPlayerEvents.LEAVE.register(player -> BLOCKED.remove(player.getUUID()));
    }

    private static PickEngine engine() {
        Triggers t = Triggers.current();
        return t == null ? null : t.engine();
    }

    private static void vote(PickEngine engine, ServerPlayer player, int slot) {
        RunState.OpenPick open = engine.run().openPick();
        boolean voting = engine.voteActive();
        if (open == null || engine.vote(player.getUUID(), slot) != PickEngine.Outcome.OK) {
            return;
        }
        if (voting && slot < open.cards().size() && open.cards().get(slot).hidden()) {
            Card real = open.cards().get(slot);
            CardView shown = Views.card(new Card(real.rarity(), real.comboId(), real.buffId(), real.debuffId(), false), WildcardsData.content());
            ServerPlayNetworking.send((ServerPlayer)player, (CustomPacketPayload)new RevealPayload(open.pickIndex(), slot, shown));
        }
    }

    public static void sendVotes() {
        Triggers t = Triggers.current();
        if (t == null) {
            return;
        }
        VoteStatePayload payload = PickNetwork.voteState(t.engine());
        for (ServerPlayer player : t.server().getPlayerList().getPlayers()) {
            ServerPlayNetworking.send((ServerPlayer)player, (CustomPacketPayload)payload);
        }
    }

    private static VoteStatePayload voteState(PickEngine engine) {
        RunState.OpenPick open = engine.run().openPick();
        List<VoteStatePayload.Vote> votes = engine.votes().entrySet().stream().map(e -> new VoteStatePayload.Vote((UUID)e.getKey(), (Integer)e.getValue())).toList();
        return new VoteStatePayload(open == null ? -1 : open.pickIndex(), engine.voteActive(), (int)Math.max(0L, engine.voteTicksLeft()), votes);
    }

    private static boolean matches(PickEngine engine, int pickIndex) {
        RunState.OpenPick open = engine.run().openPick();
        return open != null && open.pickIndex() == pickIndex;
    }

    public static boolean anyBlocked(List<ServerPlayer> players) {
        for (ServerPlayer p : players) {
            if (!BLOCKED.getOrDefault(p.getUUID(), false).booleanValue()) continue;
            return true;
        }
        return false;
    }

    public static void setBlocked(UUID player, boolean blocked) {
        BLOCKED.put(player, blocked);
    }

    private static void onJoin(ServerPlayer player) {
        PickEngine engine = PickNetwork.engine();
        if (engine == null) {
            return;
        }
        PickNetwork.sendSync(player);
        RunState.OpenPick open = engine.run().openPick();
        if (open != null) {
            ServerPlayNetworking.send((ServerPlayer)player, (CustomPacketPayload)PickNetwork.pickState(engine.run(), open, -1));
            ServerPlayNetworking.send((ServerPlayer)player, (CustomPacketPayload)PickNetwork.voteState(engine));
        }
    }

    private static PickStatePayload pickState(RunState run, RunState.OpenPick open, int changedSlot) {
        List<CardView> cards = open.cards().stream().map(c -> Views.card(c, WildcardsData.content())).toList();
        return new PickStatePayload(true, open.pickIndex(), open.source(), cards, changedSlot, run.rerollPool(), run.queue().size());
    }

    public static void sendSync(ServerPlayer player) {
        PickEngine engine = PickNetwork.engine();
        if (engine == null) {
            return;
        }
        RunState run = engine.run();
        ServerPlayNetworking.send((ServerPlayer)player, (CustomPacketPayload)new RunSyncPayload(Views.active(run, WildcardsData.content(), player.getUUID()), run.rerollPool(), run.queue().size(), run.progress(), run.pickIndex()));
    }

    public static void closeAll() {
        Triggers t = Triggers.current();
        if (t == null) {
            return;
        }
        RunState run = t.engine().run();
        PickStatePayload closed = PickStatePayload.closed(run.queue().size(), run.rerollPool());
        for (ServerPlayer player : t.server().getPlayerList().getPlayers()) {
            ServerPlayNetworking.send((ServerPlayer)player, (CustomPacketPayload)closed);
        }
    }

    public static void syncAll() {
        Triggers t = Triggers.current();
        if (t == null) {
            return;
        }
        for (ServerPlayer player : t.server().getPlayerList().getPlayers()) {
            PickNetwork.sendSync(player);
        }
    }

    private void sendToAll(PickStatePayload payload) {
        for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
            ServerPlayNetworking.send((ServerPlayer)player, (CustomPacketPayload)payload);
        }
    }

    @Override
    public void onQueued(RunState.PendingPick pick, int queueSize, boolean pickOpen) {
        PickNetwork.syncAll();
        Achievements.onQueued(this.server);
        MutableComponent message = pickOpen ? Component.translatable((String)"wildcards.queue.waiting", (Object[])new Object[]{queueSize}) : Component.translatable((String)"wildcards.pick.incoming").withStyle(ChatFormatting.GOLD);
        for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
            player.sendOverlayMessage((Component)message);
        }
    }

    @Override
    public void onMilestone(String id) {
        WorldCurse.onMilestone(this.server, id);
    }

    @Override
    public void onVotesChanged() {
        PickNetwork.sendVotes();
    }

    @Override
    public void onDropped(String source, String reason) {
        Wildcards.LOGGER.info("Wildcard from '{}' was not queued: {}", (Object)source, (Object)reason);
    }

    @Override
    public void onOpened(RunState.OpenPick open) {
        this.sendToAll(PickNetwork.pickState(PickNetwork.engine().run(), open, -1));
    }

    @Override
    public void onPickChanged(RunState.OpenPick open, int slot) {
        this.sendToAll(PickNetwork.pickState(PickNetwork.engine().run(), open, slot));
    }

    @Override
    public void onApplied(RunState.AppliedCard card, Card chosen, RunState.OpenPick from) {
        RunState run = PickNetwork.engine().run();
        boolean voted = PickNetwork.engine().voteActive();
        this.sendToAll(PickStatePayload.closed(run.queue().size(), run.rerollPool()));
        if (voted) {
            for (ServerPlayer player : this.server.getPlayerList().getPlayers()) {
                player.connection.send((Packet)new ClientboundSoundPacket(Holder.direct((Object)SoundEvents.PLAYER_LEVELUP), SoundSource.PLAYERS, player.getX(), player.getY(), player.getZ(), 0.4f, 1.4f, player.getRandom().nextLong()));
            }
        }
        this.server.getPlayerList().broadcastSystemMessage((Component)Component.translatable((String)"wildcards.pick.chosen", (Object[])new Object[]{PickText.describe(new Card(chosen.rarity(), chosen.comboId(), chosen.buffId(), chosen.debuffId(), false))}), false);
        EffectManager manager = EffectManager.current();
        if (manager != null) {
            manager.rebuild();
        }
        PickNetwork.syncAll();
    }
}

