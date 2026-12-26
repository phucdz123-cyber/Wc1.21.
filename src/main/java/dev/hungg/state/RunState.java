/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.state;

import dev.hungg.core.Card;
import dev.hungg.core.PityState;
import dev.hungg.core.Rarity;
import dev.hungg.core.SeededRng;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class RunState {
    public static final int SCHEMA_VERSION = 1;
    private Runnable listener = () -> {};
    private Long seed;
    private int pickIndex;
    private double progress;
    private final Set<String> milestones = new LinkedHashSet<String>();
    private boolean runCompleted;
    private PityState pity = PityState.ZERO;
    private boolean economyInitialised;
    private int rerollPool;
    private int rerollsGrantedByTime;
    private int rerollsUsedThisPick;
    private long playtimeTicks;
    private long intervalTicksRemaining = -1L;
    private long lastActionPickTick = -1L;
    private long nextOpenTick;
    private final Set<String> congratulated = new LinkedHashSet<String>();
    private final Set<String> usedLegendaries = new LinkedHashSet<String>();
    private final List<AppliedCard> applied = new ArrayList<AppliedCard>();
    private final Map<String, Long> scalingCounters = new LinkedHashMap<String, Long>();
    private final List<PendingPick> queue = new ArrayList<PendingPick>();
    private OpenPick openPick;

    public void setChangeListener(Runnable listener) {
        this.listener = listener;
    }

    private void changed() {
        this.listener.run();
    }

    public boolean hasSeed() {
        return this.seed != null;
    }

    public long seedOrDerive(long worldSeed) {
        if (this.seed == null) {
            this.seed = SeededRng.stream(worldSeed, 0, 0, 0, SeededRng.Purpose.INTERVAL).nextLong();
            this.changed();
        }
        return this.seed;
    }

    public void setSeed(long seed) {
        this.seed = seed;
        this.changed();
    }

    public Long seed() {
        return this.seed;
    }

    public int pickIndex() {
        return this.pickIndex;
    }

    public void setPickIndex(int pickIndex) {
        this.pickIndex = pickIndex;
        this.changed();
    }

    public double progress() {
        return this.progress;
    }

    public void setProgress(double value) {
        this.progress = Math.max(0.0, Math.min(1.0, value));
        this.changed();
    }

    public void raiseProgress(double value) {
        if (value > this.progress) {
            this.progress = Math.min(1.0, value);
            this.changed();
        }
    }

    public Set<String> milestones() {
        return Collections.unmodifiableSet(this.milestones);
    }

    public boolean reachMilestone(String id) {
        if (this.milestones.add(id)) {
            this.changed();
            return true;
        }
        return false;
    }

    public boolean runCompleted() {
        return this.runCompleted;
    }

    public void setRunCompleted(boolean completed) {
        this.runCompleted = completed;
        this.changed();
    }

    public PityState pity() {
        return this.pity;
    }

    public void setPity(PityState pity) {
        this.pity = pity;
        this.changed();
    }

    public boolean economyInitialised() {
        return this.economyInitialised;
    }

    public void initialiseEconomy(int startingRerolls) {
        if (!this.economyInitialised) {
            this.economyInitialised = true;
            this.rerollPool = startingRerolls;
            this.changed();
        }
    }

    public int rerollPool() {
        return this.rerollPool;
    }

    public void setRerollPool(int value) {
        this.rerollPool = Math.max(0, value);
        this.changed();
    }

    public void addRerolls(int amount, int cap) {
        if (amount <= 0) {
            return;
        }
        this.rerollPool = Math.max(this.rerollPool, Math.min(cap, this.rerollPool + amount));
        this.changed();
    }

    public int rerollsGrantedByTime() {
        return this.rerollsGrantedByTime;
    }

    public void setRerollsGrantedByTime(int value) {
        this.rerollsGrantedByTime = value;
        this.changed();
    }

    public int rerollsUsedThisPick() {
        return this.rerollsUsedThisPick;
    }

    public void setRerollsUsedThisPick(int value) {
        this.rerollsUsedThisPick = value;
        this.changed();
    }

    public long playtimeTicks() {
        return this.playtimeTicks;
    }

    public void setPlaytimeTicks(long value) {
        this.playtimeTicks = value;
        this.changed();
    }

    public long intervalTicksRemaining() {
        return this.intervalTicksRemaining;
    }

    public void setIntervalTicksRemaining(long value) {
        this.intervalTicksRemaining = value;
        this.changed();
    }

    public long lastActionPickTick() {
        return this.lastActionPickTick;
    }

    public void setLastActionPickTick(long value) {
        this.lastActionPickTick = value;
        this.changed();
    }

    public long nextOpenTick() {
        return this.nextOpenTick;
    }

    public void setNextOpenTick(long value) {
        this.nextOpenTick = value;
        this.changed();
    }

    public Set<String> congratulated() {
        return Collections.unmodifiableSet(this.congratulated);
    }

    public boolean markCongratulated(String playerId) {
        if (this.congratulated.add(playerId)) {
            this.changed();
            return true;
        }
        return false;
    }

    public Set<String> usedLegendaries() {
        return Collections.unmodifiableSet(this.usedLegendaries);
    }

    public List<AppliedCard> applied() {
        return Collections.unmodifiableList(this.applied);
    }

    public void applyCard(AppliedCard card) {
        this.applied.add(card);
        if (card.comboId() != null) {
            this.usedLegendaries.add(card.comboId());
        }
        this.changed();
    }

    public void replaceApplied(int index, AppliedCard card) {
        this.applied.set(index, card);
        this.changed();
    }

    public Map<String, Integer> stacks() {
        LinkedHashMap<String, Integer> out = new LinkedHashMap<String, Integer>();
        for (AppliedCard c : this.applied) {
            if (c.buffId() != null) {
                out.merge(c.buffId(), 1, Integer::sum);
            }
            if (c.debuffId() == null) continue;
            out.merge(c.debuffId(), 1, Integer::sum);
        }
        return out;
    }

    public Set<String> takenIds() {
        HashSet<String> out = new HashSet<String>(this.stacks().keySet());
        out.addAll(this.usedLegendaries);
        return out;
    }

    public Map<String, Long> scalingCounters() {
        return Collections.unmodifiableMap(this.scalingCounters);
    }

    public long scalingCounter(String key) {
        return this.scalingCounters.getOrDefault(key, 0L);
    }

    public void setScalingCounter(String key, long value) {
        this.scalingCounters.put(key, value);
        this.changed();
    }

    public List<PendingPick> queue() {
        return Collections.unmodifiableList(this.queue);
    }

    public void enqueue(PendingPick pick) {
        this.queue.add(pick);
        this.changed();
    }

    public PendingPick pollQueue() {
        if (this.queue.isEmpty()) {
            return null;
        }
        PendingPick p = this.queue.remove(0);
        this.changed();
        return p;
    }

    public void clearQueue() {
        this.queue.clear();
        this.changed();
    }

    public OpenPick openPick() {
        return this.openPick;
    }

    public void setOpenPick(OpenPick pick) {
        this.openPick = pick;
        this.changed();
    }

    public void reset() {
        this.seed = null;
        this.pickIndex = 0;
        this.progress = 0.0;
        this.milestones.clear();
        this.runCompleted = false;
        this.pity = PityState.ZERO;
        this.economyInitialised = false;
        this.rerollPool = 0;
        this.rerollsGrantedByTime = 0;
        this.rerollsUsedThisPick = 0;
        this.playtimeTicks = 0L;
        this.intervalTicksRemaining = -1L;
        this.lastActionPickTick = -1L;
        this.nextOpenTick = 0L;
        this.congratulated.clear();
        this.usedLegendaries.clear();
        this.applied.clear();
        this.scalingCounters.clear();
        this.queue.clear();
        this.openPick = null;
        this.changed();
    }

    void load(Long seed, int pickIndex, double progress, Set<String> milestones, boolean runCompleted, PityState pity, boolean economyInitialised, int rerollPool, int rerollsGrantedByTime, int rerollsUsedThisPick, long playtimeTicks, long intervalTicksRemaining, long lastActionPickTick, long nextOpenTick, Set<String> congratulated, Set<String> usedLegendaries, List<AppliedCard> applied, Map<String, Long> scalingCounters, List<PendingPick> queue, OpenPick openPick) {
        this.seed = seed;
        this.pickIndex = pickIndex;
        this.progress = progress;
        this.milestones.clear();
        this.milestones.addAll(milestones);
        this.runCompleted = runCompleted;
        this.pity = pity;
        this.economyInitialised = economyInitialised;
        this.rerollPool = rerollPool;
        this.rerollsGrantedByTime = rerollsGrantedByTime;
        this.rerollsUsedThisPick = rerollsUsedThisPick;
        this.playtimeTicks = playtimeTicks;
        this.intervalTicksRemaining = intervalTicksRemaining;
        this.lastActionPickTick = lastActionPickTick;
        this.nextOpenTick = nextOpenTick;
        this.congratulated.clear();
        this.congratulated.addAll(congratulated);
        this.usedLegendaries.clear();
        this.usedLegendaries.addAll(usedLegendaries);
        this.applied.clear();
        this.applied.addAll(applied);
        this.scalingCounters.clear();
        this.scalingCounters.putAll(scalingCounters);
        this.queue.clear();
        this.queue.addAll(queue);
        this.openPick = openPick;
    }

    public record AppliedCard(Rarity rarity, String comboId, String buffId, String debuffId, int pickIndex) {
        public static AppliedCard of(Card card, int pickIndex) {
            return new AppliedCard(card.rarity(), card.comboId(), card.buffId(), card.debuffId(), pickIndex);
        }
    }

    public record PendingPick(String source, Rarity minimum) {
    }

    public record OpenPick(int pickIndex, String source, Rarity minimum, List<Card> cards, int rerollsUsed) {
        public OpenPick {
            cards = List.copyOf(cards);
        }
    }
}

