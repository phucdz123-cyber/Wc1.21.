/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents
 *  net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
 *  net.minecraft.advancements.AdvancementHolder
 *  net.minecraft.server.MinecraftServer
 *  net.minecraft.server.PlayerAdvancements
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.boss.enderdragon.EnderDragon
 *  net.minecraft.world.entity.boss.wither.WitherBoss
 *  net.minecraft.world.level.Level
 */
package dev.hungg.achievement;

import dev.hungg.Wildcards;
import dev.hungg.data.ContentRegistry;
import dev.hungg.data.WildcardsData;
import dev.hungg.effect.EffectManager;
import dev.hungg.effect.types.CurseOf36Effect;
import dev.hungg.state.RunState;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.Level;

public final class Achievements {
    public static final String ROOT = "this_is_wild";
    public static final String WEIRD_ORE = "weird_ore";
    public static final String NOT_LIKE_THIS = "not_like_this";
    public static final String FULL_POWER = "full_power";
    public static final String SANDWORM = "sandworm";
    public static final String PLOT_ARMOR = "plot_armor";
    public static final String INCOMPREHENSIBLE = "incomprehensible";
    public static final String WHAT_IS_THIS_GAME = "what_is_this_game";
    public static final String TRIPLE_BABY = "triple_baby";
    public static final String TRUE_WITHER = "true_wither";
    public static final String OLD_TOWN_ROAD = "old_town_road";
    public static final String LEGENDARY = "legendary";
    public static final String BETTER_DRAGON = "better_dragon";
    public static final String GOTTA_PICK = "gotta_pick";
    public static final String FUNNY_NUMBER = "funny_number";
    public static final String STAY_HYDRATED = "stay_hydrated";
    public static final String PARRY_GOLEM = "parry_golem";
    public static final String ANY_PERCENT = "any_percent";
    private static final String CRITERION = "done";
    private static final long TRIPLE_WINDOW_TICKS = 1200L;
    private static final long ANY_PERCENT_TICKS = 144000L;
    private static final double DRAGON_MIN_HP = 500.0;
    private static final Set<String> SCREEN_MESS = Set.of("wildcards:camera_shake", "wildcards:high", "wildcards:australia_mode", "wildcards:poor_connection", "wildcards:dvd_screensaver", "wildcards:nervous_cursor", "wildcards:wandering_crosshair", "wildcards:deceptive_menu", "wildcards:mislabeled_hotbar", "wildcards:jittery_buttons");
    private static final Set<String> BROKEN = new HashSet<String>();
    private static final ArrayDeque<Long> RECENT_PICKS = new ArrayDeque();

    private Achievements() {
    }

    public static void register() {
        ServerPlayerEvents.JOIN.register(player -> Achievements.guard("join", () -> Achievements.awardState(player)));
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> Achievements.guard("death", () -> Achievements.onDeath(entity, source)));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            RECENT_PICKS.clear();
            BROKEN.clear();
        });
    }

    private static void guard(String key, Runnable body) {
        block3: {
            if (BROKEN.contains(key)) {
                return;
            }
            try {
                body.run();
            }
            catch (RuntimeException e) {
                if (!BROKEN.add(key)) break block3;
                Wildcards.LOGGER.error("Achievement '{}' crashed and is switched off until restart", (Object)key, (Object)e);
            }
        }
    }

    public static void award(ServerPlayer player, String id) {
        if (player == null) {
            return;
        }
        Achievements.guard(id, () -> {
            AdvancementHolder holder = player.level().getServer().getAdvancements().get(Wildcards.id(id));
            if (holder == null) {
                return;
            }
            PlayerAdvancements progress = player.getAdvancements();
            if (!progress.getOrStartProgress(holder).isDone()) {
                progress.award(holder, CRITERION);
            }
        });
    }

    public static void awardAll(MinecraftServer server, String id) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            Achievements.award(player, id);
        }
    }

    private static void awardNear(Entity at, double radius, String id) {
        Level level = at.level();
        if (!(level instanceof ServerLevel)) {
            return;
        }
        ServerLevel level2 = (ServerLevel)level;
        for (ServerPlayer player : level2.players()) {
            if (player.isSpectator() || !(player.distanceToSqr(at) <= radius * radius)) continue;
            Achievements.award(player, id);
        }
    }

    public static boolean active(String id) {
        EffectManager manager = EffectManager.current();
        return manager != null && (manager.run().stacks().containsKey(id) || manager.run().usedLegendaries().contains(id));
    }

    public static void onCardsChanged(MinecraftServer server, RunState run) {
        Achievements.guard("state", () -> {
            for (String id : Achievements.satisfied(run)) {
                Achievements.awardAll(server, id);
            }
        });
    }

    private static void awardState(ServerPlayer player) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return;
        }
        for (String id : Achievements.satisfied(manager.run())) {
            Achievements.award(player, id);
        }
    }

    private static List<String> satisfied(RunState run) {
        List<RunState.AppliedCard> applied = run.applied();
        if (applied.isEmpty()) {
            return List.of();
        }
        Map<String, Integer> stacks = run.stacks();
        ArrayList<String> out = new ArrayList<String>();
        out.add(ROOT);
        if (stacks.containsKey("wildcards:dvd_screensaver")) {
            out.add(NOT_LIKE_THIS);
        }
        if (stacks.containsKey("wildcards:eternal_night") && applied.stream().anyMatch(c -> "wildcards:vampire".equals(c.comboId()))) {
            out.add(FULL_POWER);
        }
        if (stacks.keySet().containsAll(SCREEN_MESS)) {
            out.add(WHAT_IS_THIS_GAME);
        }
        if (applied.stream().filter(c -> c.comboId() != null).count() >= 5L) {
            out.add(LEGENDARY);
        }
        ContentRegistry content = WildcardsData.content();
        if (applied.size() >= content.modifiers().size() / 2 + content.combos().size() && Achievements.coversTheDeck(run)) {
            out.add(GOTTA_PICK);
        }
        return out;
    }

    private static boolean coversTheDeck(RunState run) {
        Set<String> taken = run.takenIds();
        ContentRegistry content = WildcardsData.content();
        return content.modifiers().stream().allMatch(m -> taken.contains(m.id())) && content.combos().stream().allMatch(c -> taken.contains(c.id()));
    }

    public static void onQueued(MinecraftServer server) {
        Achievements.guard(TRIPLE_BABY, () -> {
            long now = server.overworld().getGameTime();
            RECENT_PICKS.addLast(now);
            while (!RECENT_PICKS.isEmpty() && now - RECENT_PICKS.peekFirst() > 1200L) {
                RECENT_PICKS.pollFirst();
            }
            while (RECENT_PICKS.size() > 3) {
                RECENT_PICKS.pollFirst();
            }
            if (RECENT_PICKS.size() == 3) {
                Achievements.awardAll(server, TRIPLE_BABY);
            }
        });
    }

    private static void onDeath(LivingEntity entity, DamageSource source) {
        if (entity instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)entity;
            if (source.is(CurseOf36Effect.CURSE)) {
                Achievements.award(player, FUNNY_NUMBER);
            }
            return;
        }
        boolean wither = entity instanceof WitherBoss;
        if (!wither && !(entity instanceof EnderDragon)) {
            return;
        }
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return;
        }
        if (wither) {
            if (Achievements.active("wildcards:withers_true_power")) {
                Achievements.awardNear((Entity)entity, 64.0, TRUE_WITHER);
            }
            return;
        }
        if (Achievements.active("wildcards:fireball_barrage") && (double)entity.getMaxHealth() > 500.0) {
            Achievements.awardNear((Entity)entity, 128.0, BETTER_DRAGON);
        }
        if (Achievements.active("wildcards:speedrunners_curse") && manager.run().playtimeTicks() <= 144000L) {
            Achievements.awardNear((Entity)entity, 128.0, ANY_PERCENT);
        }
    }
}

