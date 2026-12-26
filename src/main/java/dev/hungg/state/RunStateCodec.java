/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.datafixers.kinds.App
 *  com.mojang.datafixers.kinds.Applicative
 *  com.mojang.serialization.Codec
 *  com.mojang.serialization.DataResult
 *  com.mojang.serialization.codecs.RecordCodecBuilder
 */
package dev.hungg.state;

import com.mojang.datafixers.kinds.App;
import com.mojang.datafixers.kinds.Applicative;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.hungg.core.Card;
import dev.hungg.core.PityState;
import dev.hungg.core.Rarity;
import dev.hungg.state.RunState;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class RunStateCodec {
    static final Codec<Rarity> RARITY = Codec.STRING.comapFlatMap(s -> {
        try {
            return DataResult.success((Object)((Object)Rarity.valueOf(s.toUpperCase(Locale.ROOT))));
        }
        catch (IllegalArgumentException e) {
            return DataResult.error(() -> "Unknown rarity '" + s + "'");
        }
    }, r -> r.name().toLowerCase(Locale.ROOT));
    static final Codec<Card> CARD = RecordCodecBuilder.create(i -> i.group((App)RARITY.fieldOf("rarity").forGetter(Card::rarity), (App)Codec.STRING.optionalFieldOf("combo").forGetter(c -> Optional.ofNullable(c.comboId())), (App)Codec.STRING.optionalFieldOf("buff").forGetter(c -> Optional.ofNullable(c.buffId())), (App)Codec.STRING.optionalFieldOf("debuff").forGetter(c -> Optional.ofNullable(c.debuffId())), (App)Codec.BOOL.optionalFieldOf("hidden", (Object)false).forGetter(Card::hidden)).apply((Applicative)i, (r, combo, buff, debuff, hidden) -> new Card((Rarity)((Object)((Object)r)), combo.orElse(null), buff.orElse(null), debuff.orElse(null), (boolean)hidden)));
    static final Codec<RunState.AppliedCard> APPLIED = RecordCodecBuilder.create(i -> i.group((App)RARITY.fieldOf("rarity").forGetter(RunState.AppliedCard::rarity), (App)Codec.STRING.optionalFieldOf("combo").forGetter(c -> Optional.ofNullable(c.comboId())), (App)Codec.STRING.optionalFieldOf("buff").forGetter(c -> Optional.ofNullable(c.buffId())), (App)Codec.STRING.optionalFieldOf("debuff").forGetter(c -> Optional.ofNullable(c.debuffId())), (App)Codec.INT.optionalFieldOf("pick", (Object)0).forGetter(RunState.AppliedCard::pickIndex)).apply((Applicative)i, (r, combo, buff, debuff, pick) -> new RunState.AppliedCard((Rarity)((Object)((Object)r)), combo.orElse(null), buff.orElse(null), debuff.orElse(null), (int)pick)));
    static final Codec<RunState.PendingPick> PENDING = RecordCodecBuilder.create(i -> i.group((App)Codec.STRING.optionalFieldOf("source", (Object)"unknown").forGetter(RunState.PendingPick::source), (App)RARITY.optionalFieldOf("minimum", (Object)Rarity.COMMON).forGetter(RunState.PendingPick::minimum)).apply((Applicative)i, RunState.PendingPick::new));
    static final Codec<RunState.OpenPick> OPEN = RecordCodecBuilder.create(i -> i.group((App)Codec.INT.fieldOf("pick").forGetter(RunState.OpenPick::pickIndex), (App)Codec.STRING.optionalFieldOf("source", (Object)"unknown").forGetter(RunState.OpenPick::source), (App)RARITY.optionalFieldOf("minimum", (Object)Rarity.COMMON).forGetter(RunState.OpenPick::minimum), (App)CARD.listOf().fieldOf("cards").forGetter(RunState.OpenPick::cards), (App)Codec.INT.optionalFieldOf("rerolls_used", (Object)0).forGetter(RunState.OpenPick::rerollsUsed)).apply((Applicative)i, RunState.OpenPick::new));
    static final Codec<PityState> PITY = RecordCodecBuilder.create(i -> i.group((App)Codec.INT.optionalFieldOf("uncommon", (Object)0).forGetter(PityState::uncommon), (App)Codec.INT.optionalFieldOf("rare", (Object)0).forGetter(PityState::rare), (App)Codec.INT.optionalFieldOf("epic", (Object)0).forGetter(PityState::epic), (App)Codec.INT.optionalFieldOf("legendary", (Object)0).forGetter(PityState::legendary)).apply((Applicative)i, PityState::new));
    public static final Codec<RunState> CODEC = Snapshot.CODEC.xmap(Snapshot::toState, Snapshot::from);

    private RunStateCodec() {
    }

    private record Snapshot(Core core, Timers timers, Economy economy, Cards cards, Queue queue) {
        static final Codec<Snapshot> CODEC = RecordCodecBuilder.create(i -> i.group((App)Core.CODEC.optionalFieldOf("core", (Object)new Core(1, Optional.empty(), 0, 0.0, List.of(), false, List.of())).forGetter(Snapshot::core), (App)Timers.CODEC.optionalFieldOf("timers", (Object)new Timers(0L, -1L, -1L, 0L)).forGetter(Snapshot::timers), (App)Economy.CODEC.optionalFieldOf("economy", (Object)new Economy(false, 0, 0, 0, PityState.ZERO)).forGetter(Snapshot::economy), (App)Cards.CODEC.optionalFieldOf("cards", (Object)new Cards(List.of(), List.of(), Map.of())).forGetter(Snapshot::cards), (App)Queue.CODEC.optionalFieldOf("queue", (Object)new Queue(List.of(), Optional.empty())).forGetter(Snapshot::queue)).apply((Applicative)i, Snapshot::new));

        static Snapshot from(RunState s) {
            return new Snapshot(new Core(1, Optional.ofNullable(s.seed()), s.pickIndex(), s.progress(), List.copyOf(s.milestones()), s.runCompleted(), List.copyOf(s.congratulated())), new Timers(s.playtimeTicks(), s.intervalTicksRemaining(), s.lastActionPickTick(), s.nextOpenTick()), new Economy(s.economyInitialised(), s.rerollPool(), s.rerollsGrantedByTime(), s.rerollsUsedThisPick(), s.pity()), new Cards(List.copyOf(s.usedLegendaries()), List.copyOf(s.applied()), Map.copyOf(s.scalingCounters())), new Queue(List.copyOf(s.queue()), Optional.ofNullable(s.openPick())));
        }

        RunState toState() {
            RunState s = new RunState();
            LinkedHashSet<String> milestones = new LinkedHashSet<String>(this.core.milestones());
            s.load(this.core.seed().orElse(null), this.core.pickIndex(), this.core.progress(), milestones, this.core.completed(), this.economy.pity(), this.economy.initialised(), this.economy.pool(), this.economy.grantedByTime(), this.economy.usedThisPick(), this.timers.playtime(), this.timers.intervalRemaining(), this.timers.lastAction(), this.timers.nextOpen(), new LinkedHashSet<String>(this.core.congratulated()), new LinkedHashSet<String>(this.cards.usedLegendaries()), this.cards.applied(), this.cards.scaling(), this.queue.pending(), this.queue.open().orElse(null));
            return s;
        }
    }

    private record Queue(List<RunState.PendingPick> pending, Optional<RunState.OpenPick> open) {
        static final Codec<Queue> CODEC = RecordCodecBuilder.create(i -> i.group((App)PENDING.listOf().optionalFieldOf("pending", List.of()).forGetter(Queue::pending), (App)OPEN.optionalFieldOf("open").forGetter(Queue::open)).apply((Applicative)i, Queue::new));
    }

    private record Cards(List<String> usedLegendaries, List<RunState.AppliedCard> applied, Map<String, Long> scaling) {
        static final Codec<Cards> CODEC = RecordCodecBuilder.create(i -> i.group((App)Codec.STRING.listOf().optionalFieldOf("used_legendaries", List.of()).forGetter(Cards::usedLegendaries), (App)APPLIED.listOf().optionalFieldOf("applied", List.of()).forGetter(Cards::applied), (App)Codec.unboundedMap((Codec)Codec.STRING, (Codec)Codec.LONG).optionalFieldOf("scaling_counters", Map.of()).forGetter(Cards::scaling)).apply((Applicative)i, Cards::new));
    }

    private record Economy(boolean initialised, int pool, int grantedByTime, int usedThisPick, PityState pity) {
        static final Codec<Economy> CODEC = RecordCodecBuilder.create(i -> i.group((App)Codec.BOOL.optionalFieldOf("initialised", (Object)false).forGetter(Economy::initialised), (App)Codec.INT.optionalFieldOf("reroll_pool", (Object)0).forGetter(Economy::pool), (App)Codec.INT.optionalFieldOf("rerolls_granted_by_time", (Object)0).forGetter(Economy::grantedByTime), (App)Codec.INT.optionalFieldOf("rerolls_used_this_pick", (Object)0).forGetter(Economy::usedThisPick), (App)PITY.optionalFieldOf("pity", (Object)PityState.ZERO).forGetter(Economy::pity)).apply((Applicative)i, Economy::new));
    }

    private record Timers(long playtime, long intervalRemaining, long lastAction, long nextOpen) {
        static final Codec<Timers> CODEC = RecordCodecBuilder.create(i -> i.group((App)Codec.LONG.optionalFieldOf("playtime_ticks", (Object)0L).forGetter(Timers::playtime), (App)Codec.LONG.optionalFieldOf("interval_remaining_ticks", (Object)-1L).forGetter(Timers::intervalRemaining), (App)Codec.LONG.optionalFieldOf("last_action_pick_tick", (Object)-1L).forGetter(Timers::lastAction), (App)Codec.LONG.optionalFieldOf("next_open_tick", (Object)0L).forGetter(Timers::nextOpen)).apply((Applicative)i, Timers::new));
    }

    private record Core(int schema, Optional<Long> seed, int pickIndex, double progress, List<String> milestones, boolean completed, List<String> congratulated) {
        static final Codec<Core> CODEC = RecordCodecBuilder.create(i -> i.group((App)Codec.INT.optionalFieldOf("schema", (Object)1).forGetter(Core::schema), (App)Codec.LONG.optionalFieldOf("seed").forGetter(Core::seed), (App)Codec.INT.optionalFieldOf("pick_index", (Object)0).forGetter(Core::pickIndex), (App)Codec.DOUBLE.optionalFieldOf("progress", (Object)0.0).forGetter(Core::progress), (App)Codec.STRING.listOf().optionalFieldOf("milestones", List.of()).forGetter(Core::milestones), (App)Codec.BOOL.optionalFieldOf("completed", (Object)false).forGetter(Core::completed), (App)Codec.STRING.listOf().optionalFieldOf("congratulated", List.of()).forGetter(Core::congratulated)).apply((Applicative)i, Core::new));
    }
}

