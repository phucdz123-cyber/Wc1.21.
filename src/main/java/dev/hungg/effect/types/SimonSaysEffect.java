/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.ChatFormatting
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket
 *  net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket
 *  net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.achievement.Achievements;
import dev.hungg.data.DataException;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import dev.hungg.effect.types.StillDamageEffect;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;

public final class SimonSaysEffect
extends Effect
implements Hooks.Ticking,
Hooks.Click {
    private static final float LOOK_LIMIT = 60.0f;
    private static final double STILL_DISTANCE_SQ = 1.0E-4;
    private final int intervalTicks;
    private final int windowTicks;
    private final float damage;
    private final int stillTicksNeeded;
    private final Task fixedTask;
    private final int copies;
    private final Map<UUID, Progress> round = new HashMap<UUID, Progress>();
    private Task task;
    private long roundEnd;
    private long nextRound = -1L;

    private SimonSaysEffect(String key, int intervalTicks, int windowTicks, float damage, int stillTicksNeeded, Task fixedTask, int copies) {
        super(key);
        this.copies = copies;
        this.intervalTicks = intervalTicks;
        this.windowTicks = windowTicks;
        this.damage = damage;
        this.stillTicksNeeded = stillTicksNeeded;
        this.fixedTask = fixedTask;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        double seconds = f.number("interval_seconds", 30.0, 5.0, 3600.0);
        int interval = (int)Math.max(200L, Math.round(seconds * 20.0));
        int window = (int)Math.round(f.number("window_seconds", 3.0, 1.0, 60.0) * 20.0);
        String named = f.string("task", "random");
        Task fixed = null;
        if (!named.equals("random")) {
            for (Task t : Task.values()) {
                if (!t.key.equals(named)) continue;
                fixed = t;
            }
            if (fixed == null) {
                throw new DataException("effect " + key + ": task: expected random, click_up, click_down, jump, sneak or stay_still, got '" + named + "'");
            }
        }
        return new SimonSaysEffect(key, interval, window, (float)f.number("damage", 2.0, 0.0, 100.0), (int)Math.round(f.number("still_seconds", 1.0, 0.25, 10.0) * 20.0), fixed, applications.size());
    }

    @Override
    public void tick(EffectContext ctx) {
        long now = ctx.gameTime();
        if (this.task == null) {
            if (this.nextRound < 0L) {
                this.nextRound = now + (long)this.intervalTicks;
            }
            if (now >= this.nextRound) {
                this.startRound(ctx, now);
            }
            return;
        }
        for (ServerPlayer player : ctx.players()) {
            boolean success;
            Progress p = this.round.get(player.getUUID());
            if (p == null || p.done || !player.isAlive()) continue;
            boolean jump = player.getLastClientInput().jump();
            boolean pressed = jump && !p.jumpHeld;
            p.jumpHeld = jump;
            if (!(success = (switch (this.task.ordinal()) {
                case 2 -> pressed;
                case 3 -> player.isShiftKeyDown();
                case 4 -> this.still(player, p);
                default -> false;
            }))) continue;
            this.succeed(player, p);
        }
        if (now >= this.roundEnd) {
            this.endRound(ctx);
        }
    }

    private boolean still(ServerPlayer player, Progress p) {
        Vec3 pos = player.position();
        if (p.last == null || pos.distanceToSqr(p.last) > 1.0E-4) {
            p.last = pos;
            p.stillTicks = 0;
            return false;
        }
        return ++p.stillTicks >= this.stillTicksNeeded;
    }

    @Override
    public void onClick(EffectContext ctx, ServerPlayer player) {
        boolean rightWay;
        if (this.task != Task.CLICK_UP && this.task != Task.CLICK_DOWN) {
            return;
        }
        Progress p = this.round.get(player.getUUID());
        if (p == null || p.done || !player.isAlive()) {
            return;
        }
        boolean bl = this.task == Task.CLICK_UP ? player.getXRot() <= -60.0f : (rightWay = player.getXRot() >= 60.0f);
        if (rightWay) {
            this.succeed(player, p);
        }
    }

    private void startRound(EffectContext ctx, long now) {
        this.task = this.fixedTask != null ? this.fixedTask : Task.values()[ThreadLocalRandom.current().nextInt(Task.values().length)];
        this.roundEnd = now + (long)this.windowTicks;
        this.nextRound = now + (long)this.intervalTicks;
        this.round.clear();
        MutableComponent text = Component.translatable((String)("wildcards.simon." + this.task.key)).withStyle(new ChatFormatting[]{ChatFormatting.AQUA, ChatFormatting.BOLD});
        for (ServerPlayer player : ctx.players()) {
            if (!player.isAlive() || player.isSpectator()) continue;
            Progress p = new Progress();
            p.last = player.position();
            p.jumpHeld = player.getLastClientInput().jump();
            this.round.put(player.getUUID(), p);
            SimonSaysEffect.show(player, (Component)text, this.windowTicks);
            player.level().playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.7f, 1.2f);
        }
    }

    private void endRound(EffectContext ctx) {
        for (ServerPlayer player : ctx.players()) {
            ServerLevel serverLevel;
            Progress p = this.round.get(player.getUUID());
            if (p == null || p.done || !player.isAlive() || !((serverLevel = player.level()) instanceof ServerLevel)) continue;
            ServerLevel level = serverLevel;
            player.sendOverlayMessage((Component)Component.translatable((String)"wildcards.simon.fail").withStyle(ChatFormatting.RED));
            level.playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8f, 1.0f);
            player.hurtServer(level, StillDamageEffect.trueDamage(level), this.damage);
        }
        this.round.clear();
        this.task = null;
    }

    private static void show(ServerPlayer player, Component text, int stay) {
        player.connection.send((Packet)new ClientboundSetTitlesAnimationPacket(0, Math.max(5, stay), 6));
        player.connection.send((Packet)new ClientboundSetTitleTextPacket((Component)Component.literal((String)" ")));
        player.connection.send((Packet)new ClientboundSetSubtitleTextPacket(text));
    }

    private void succeed(ServerPlayer player, Progress p) {
        p.done = true;
        SimonSaysEffect.show(player, (Component)Component.translatable((String)("wildcards.simon." + this.task.key)).withStyle(new ChatFormatting[]{ChatFormatting.GREEN, ChatFormatting.BOLD}), (int)Math.max(10L, this.roundEnd - player.level().getGameTime()));
        if (Achievements.active("wildcards:enchanting_table_grammar")) {
            Achievements.award(player, "incomprehensible");
        }
        for (int i = 0; i < this.copies; ++i) {
            ServerLevel serverLevel;
            ItemStack reward = SimonSaysEffect.rollReward();
            if (player.getInventory().add(reward) || !((serverLevel = player.level()) instanceof ServerLevel)) continue;
            ServerLevel level = serverLevel;
            player.spawnAtLocation(level, reward);
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.4f);
    }

    static ItemStack rollReward() {
        double roll = ThreadLocalRandom.current().nextDouble();
        if (roll < 0.7) {
            return new ItemStack((ItemLike)Items.EMERALD);
        }
        if (roll < 0.8) {
            return new ItemStack((ItemLike)Items.IRON_INGOT);
        }
        if (roll < 0.9) {
            return new ItemStack((ItemLike)Items.DIAMOND);
        }
        if (roll < 0.95) {
            return new ItemStack((ItemLike)Items.GOLD_INGOT);
        }
        return new ItemStack((ItemLike)Items.LAPIS_LAZULI);
    }

    @Override
    public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
        this.round.remove(player.getUUID());
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.num((double)this.intervalTicks / 20.0), Fmt.num((double)this.windowTicks / 20.0), Fmt.num(this.damage));
    }

    private static enum Task {
        CLICK_UP("click_up"),
        CLICK_DOWN("click_down"),
        JUMP("jump"),
        SNEAK("sneak"),
        STAY_STILL("stay_still");

        final String key;

        private Task(String key) {
            this.key = key;
        }
    }

    private static final class Progress {
        boolean done;
        boolean jumpHeld;
        int stillTicks;
        Vec3 last;

        private Progress() {
        }
    }
}

