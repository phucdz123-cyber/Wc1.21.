/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.trigger;

import dev.hungg.config.WildcardsConfig;
import dev.hungg.core.Card;
import dev.hungg.core.CardGenerator;
import dev.hungg.core.CardPool;
import dev.hungg.core.Rarity;
import dev.hungg.core.SeededRng;
import dev.hungg.state.RunState;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.DoubleSupplier;
import java.util.function.LongSupplier;
import java.util.function.Supplier;

public final class PickEngine {
    public static final int REROLL_EXTENSION_TICKS = 100;
    public static final int DIMENSION_PICK_DELAY_TICKS = 60;
    public static final String INTERVAL_SOURCE = "interval";
    private final RunState run;
    private final Supplier<WildcardsConfig> config;
    private final Supplier<CardPool> pool;
    private final LongSupplier worldSeed;
    private final Listener listener;
    private double multiplier = 1.0;
    private boolean multiplayer;
    private long intervalTotal;
    private final Map<UUID, Integer> votes = new LinkedHashMap<UUID, Integer>();
    private boolean voteActive;
    private long voteTicksLeft = -1L;
    private Set<UUID> lastOnline = Set.of();

    public PickEngine(RunState run, Supplier<WildcardsConfig> config, Supplier<CardPool> pool, LongSupplier worldSeed, Listener listener) {
        this.run = run;
        this.config = config;
        this.pool = pool;
        this.worldSeed = worldSeed;
        this.listener = listener;
    }

    public RunState run() {
        return this.run;
    }

    private WildcardsConfig currentConfig() {
        WildcardsConfig c = this.config.get();
        return this.multiplayer ? c.forMultiplayer() : c;
    }

    public long intervalTotalTicks() {
        return this.intervalTotal;
    }

    public void tick(Env env) {
        this.multiplayer = env.voting();
        WildcardsConfig c = this.currentConfig();
        this.multiplier = env.intervalMultiplier();
        this.run.initialiseEconomy(c.rerollStart());
        if (env.counting()) {
            long playtime = this.run.playtimeTicks() + 1L;
            this.run.setPlaytimeTicks(playtime);
            this.grantTimedRerolls(c, playtime);
            long remaining = this.run.intervalTicksRemaining();
            if (remaining < 0L) {
                this.scheduleInterval(c);
            } else if (remaining <= 1L) {
                this.enqueueAutomatic(INTERVAL_SOURCE, Rarity.COMMON, c);
                this.scheduleInterval(c);
            } else {
                this.run.setIntervalTicksRemaining(remaining - 1L);
            }
        }
        this.lastOnline = env.online();
        if (this.run.openPick() == null && !this.run.queue().isEmpty() && env.canOpen() && this.run.playtimeTicks() >= this.run.nextOpenTick()) {
            this.open(this.run.pollQueue(), c);
        }
        this.tickVote(env, c);
    }

    public boolean voteActive() {
        return this.voteActive;
    }

    public long voteTicksLeft() {
        return this.voteTicksLeft;
    }

    public Map<UUID, Integer> votes() {
        return new LinkedHashMap<UUID, Integer>(this.votes);
    }

    private void tickVote(Env env, WildcardsConfig c) {
        if (this.run.openPick() == null) {
            this.clearVote();
            return;
        }
        if (!env.voting()) {
            if (this.voteActive) {
                this.clearVote();
            }
            return;
        }
        if (!this.voteActive) {
            this.voteActive = true;
            this.voteTicksLeft = (long)c.voteSeconds() * 20L;
            this.listener.onVotesChanged();
        }
        if (this.votes.keySet().removeIf(id -> !env.online().contains(id))) {
            this.listener.onVotesChanged();
        }
        if (this.allVoted()) {
            this.resolveVote();
            return;
        }
        if (--this.voteTicksLeft <= 0L) {
            this.resolveVote();
        }
    }

    private boolean allVoted() {
        return !this.lastOnline.isEmpty() && this.votes.keySet().containsAll(this.lastOnline);
    }

    private void clearVote() {
        boolean had = this.voteActive || !this.votes.isEmpty();
        this.votes.clear();
        this.voteActive = false;
        this.voteTicksLeft = -1L;
        if (had) {
            this.listener.onVotesChanged();
        }
    }

    public Outcome vote(UUID player, int slot) {
        RunState.OpenPick open = this.run.openPick();
        if (open == null) {
            return Outcome.NO_OPEN_PICK;
        }
        if (slot < 0 || slot >= open.cards().size()) {
            return Outcome.BAD_SLOT;
        }
        if (!this.voteActive) {
            return this.choose(slot);
        }
        this.votes.put(player, slot);
        this.listener.onVotesChanged();
        if (this.allVoted()) {
            this.resolveVote();
        }
        return Outcome.OK;
    }

    private void resolveVote() {
        RunState.OpenPick open = this.run.openPick();
        if (open == null) {
            this.clearVote();
            return;
        }
        int cards = open.cards().size();
        int[] counts = new int[cards];
        for (int slot : this.votes.values()) {
            if (slot < 0 || slot >= cards) continue;
            int n = slot;
            counts[n] = counts[n] + 1;
        }
        int best = 0;
        for (int count : counts) {
            best = Math.max(best, count);
        }
        ArrayList<Integer> winners = new ArrayList<Integer>();
        for (int i = 0; i < cards; ++i) {
            if (counts[i] != best) continue;
            winners.add(i);
        }
        long seed = this.run.seedOrDerive(this.worldSeed.getAsLong());
        int pick = (Integer)winners.get(SeededRng.stream(seed, open.pickIndex(), 0, open.rerollsUsed(), SeededRng.Purpose.TIEBREAK).nextInt(winners.size()));
        this.choose(pick);
    }

    private void grantTimedRerolls(WildcardsConfig c, long playtime) {
        if (c.rerollRegenMinutes() <= 0) {
            return;
        }
        long due = playtime / ((long)c.rerollRegenMinutes() * 60L * 20L);
        while ((long)this.run.rerollsGrantedByTime() < due) {
            this.run.addRerolls(1, c.rerollCap());
            this.run.setRerollsGrantedByTime(this.run.rerollsGrantedByTime() + 1);
        }
    }

    private void scheduleInterval(WildcardsConfig c) {
        long seed = this.run.seedOrDerive(this.worldSeed.getAsLong());
        double roll = SeededRng.stream(seed, this.run.pickIndex(), this.run.queue().size(), 0, SeededRng.Purpose.INTERVAL).nextDouble();
        double seconds = (double)c.intervalMinSeconds() + (double)(c.intervalMaxSeconds() - c.intervalMinSeconds()) * roll;
        this.intervalTotal = Math.max(1L, Math.round(seconds * 20.0 * this.multiplier));
        this.run.setIntervalTicksRemaining(this.intervalTotal);
    }

    public boolean triggerAction(String action, DoubleSupplier roll) {
        WildcardsConfig c = this.currentConfig();
        double chance = c.actionChances().getOrDefault(action, 0.0);
        if (chance <= 0.0) {
            return false;
        }
        long now = this.run.playtimeTicks();
        long last = this.run.lastActionPickTick();
        if (last >= 0L && now - last < (long)c.actionCooldownSeconds() * 20L) {
            return false;
        }
        if (roll.getAsDouble() >= chance) {
            return false;
        }
        if (!this.enqueueAutomatic("action:" + action, Rarity.COMMON, c)) {
            return false;
        }
        this.run.setLastActionPickTick(now);
        return true;
    }

    public boolean reachMilestone(String id) {
        if (!this.run.reachMilestone(id)) {
            return false;
        }
        WildcardsConfig c = this.config.get();
        this.run.initialiseEconomy(c.rerollStart());
        this.run.raiseProgress(c.progressFor(id));
        if (id.equals("enter_nether")) {
            this.run.addRerolls(c.rerollOnNether(), c.rerollCap());
        }
        if (id.equals("enter_end")) {
            this.run.addRerolls(c.rerollOnEnd(), c.rerollCap());
        }
        if (!id.equals("start")) {
            this.enqueueForced("milestone:" + id, c.guaranteeFor(id));
        }
        if (id.equals("enter_nether") || id.equals("enter_end")) {
            this.run.setNextOpenTick(Math.max(this.run.nextOpenTick(), this.run.playtimeTicks() + 60L));
        }
        this.listener.onMilestone(id);
        return true;
    }

    public void enqueueForced(String source, Rarity minimum) {
        RunState.PendingPick pick = new RunState.PendingPick(source, minimum);
        this.run.enqueue(pick);
        this.listener.onQueued(pick, this.run.queue().size(), this.run.openPick() != null);
    }

    private boolean enqueueAutomatic(String source, Rarity minimum, WildcardsConfig c) {
        if (this.run.queue().size() >= c.queueCap()) {
            this.listener.onDropped(source, "queue full");
            return false;
        }
        this.enqueueForced(source, minimum);
        return true;
    }

    private void open(RunState.PendingPick pending, WildcardsConfig c) {
        List<Card> cards;
        long seed = this.run.seedOrDerive(this.worldSeed.getAsLong());
        List<Rarity> floors = PickEngine.floorsOf(pending.source(), c);
        try {
            cards = new CardGenerator(c.toGenerationConfig()).generate(new CardGenerator.PickContext(seed, this.run.pickIndex(), this.run.progress(), pending.minimum(), this.run.pity(), this.run.pickIndex() == 0, floors), this.pool.get());
        }
        catch (RuntimeException e) {
            this.listener.onDropped(pending.source(), "could not generate cards: " + e.getMessage());
            return;
        }
        List<Rarity> rolled = cards.stream().map(Card::rarity).toList();
        if (this.run.pickIndex() != 0 && !floors.contains((Object)Rarity.LEGENDARY)) {
            this.run.setPity(this.run.pity().after(rolled));
        }
        RunState.OpenPick open = new RunState.OpenPick(this.run.pickIndex(), pending.source(), pending.minimum(), cards, 0);
        this.run.setPickIndex(this.run.pickIndex() + 1);
        this.run.setOpenPick(open);
        this.listener.onOpened(open);
    }

    private static List<Rarity> floorsOf(String source, WildcardsConfig c) {
        return source.startsWith("milestone:") ? c.floorsFor(source.substring("milestone:".length())) : List.of();
    }

    public Outcome choose(int slot) {
        RunState.OpenPick open = this.run.openPick();
        if (open == null) {
            return Outcome.NO_OPEN_PICK;
        }
        if (slot < 0 || slot >= open.cards().size()) {
            return Outcome.BAD_SLOT;
        }
        WildcardsConfig c = this.config.get();
        RunState.AppliedCard applied = RunState.AppliedCard.of(open.cards().get(slot), open.pickIndex());
        this.run.applyCard(applied);
        this.run.setOpenPick(null);
        this.clearVote();
        this.run.setNextOpenTick(this.run.playtimeTicks() + (long)c.nextPickDelayTicks());
        this.listener.onApplied(applied, open.cards().get(slot), open);
        return Outcome.OK;
    }

    public Outcome reroll(int slot) {
        Card replacement;
        RunState.OpenPick open = this.run.openPick();
        if (open == null) {
            return Outcome.NO_OPEN_PICK;
        }
        if (slot < 0 || slot >= open.cards().size()) {
            return Outcome.BAD_SLOT;
        }
        if (this.run.rerollPool() <= 0) {
            return Outcome.NO_REROLLS;
        }
        WildcardsConfig c = this.config.get();
        long seed = this.run.seedOrDerive(this.worldSeed.getAsLong());
        int rerollIndex = open.rerollsUsed() + 1;
        try {
            replacement = new CardGenerator(c.toGenerationConfig()).reroll(new CardGenerator.PickContext(seed, open.pickIndex(), this.run.progress(), open.minimum(), this.run.pity(), false, PickEngine.floorsOf(open.source(), c)), open.cards(), slot, rerollIndex, this.pool.get());
        }
        catch (RuntimeException e) {
            return Outcome.GENERATION_FAILED;
        }
        ArrayList<Card> cards = new ArrayList<Card>(open.cards());
        cards.set(slot, replacement);
        this.run.setRerollPool(this.run.rerollPool() - 1);
        List<Rarity> rolled = List.of(replacement.rarity());
        if (!PickEngine.floorsOf(open.source(), c).contains((Object)Rarity.LEGENDARY)) {
            this.run.setPity(this.run.pity().after(rolled));
        }
        RunState.OpenPick changed = new RunState.OpenPick(open.pickIndex(), open.source(), open.minimum(), cards, rerollIndex);
        this.run.setOpenPick(changed);
        if (this.voteActive) {
            this.votes.values().removeIf(v -> v == slot);
            this.voteTicksLeft += 100L;
            this.listener.onVotesChanged();
        }
        this.listener.onPickChanged(changed, slot);
        return Outcome.OK;
    }

    public static interface Listener {
        default public void onQueued(RunState.PendingPick pick, int queueSize, boolean pickOpen) {
        }

        default public void onDropped(String source, String reason) {
        }

        default public void onOpened(RunState.OpenPick open) {
        }

        default public void onPickChanged(RunState.OpenPick open, int slot) {
        }

        default public void onApplied(RunState.AppliedCard card, Card chosen, RunState.OpenPick from) {
        }

        default public void onVotesChanged() {
        }

        default public void onMilestone(String id) {
        }
    }

    public record Env(boolean counting, boolean canOpen, double intervalMultiplier, boolean voting, Set<UUID> online) {
        public Env {
            online = Set.copyOf(online);
        }

        public Env(boolean counting, boolean canOpen, double intervalMultiplier) {
            this(counting, canOpen, intervalMultiplier, false, Set.of());
        }
    }

    public static enum Outcome {
        OK,
        NO_OPEN_PICK,
        BAD_SLOT,
        NO_REROLLS,
        GENERATION_FAILED;

    }
}

