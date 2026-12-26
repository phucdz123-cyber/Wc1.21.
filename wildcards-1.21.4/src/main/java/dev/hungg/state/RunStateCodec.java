package dev.hungg.state;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.hungg.core.Card;
import dev.hungg.core.PityState;
import dev.hungg.core.Rarity;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class RunStateCodec {
   static final Codec<Rarity> RARITY = Codec.STRING.comapFlatMap(s -> {
      try {
         return DataResult.success(Rarity.valueOf(s.toUpperCase(Locale.ROOT)));
      } catch (IllegalArgumentException e) {
         return DataResult.error(() -> "Unknown rarity '" + s + "'");
      }
   }, r -> r.name().toLowerCase(Locale.ROOT));
   static final Codec<Card> CARD = RecordCodecBuilder.create(
      i -> i.group(
            RARITY.fieldOf("rarity").forGetter(Card::rarity),
            Codec.STRING.optionalFieldOf("combo").forGetter(c -> Optional.ofNullable(c.comboId())),
            Codec.STRING.optionalFieldOf("buff").forGetter(c -> Optional.ofNullable(c.buffId())),
            Codec.STRING.optionalFieldOf("debuff").forGetter(c -> Optional.ofNullable(c.debuffId())),
            Codec.BOOL.optionalFieldOf("hidden", false).forGetter(Card::hidden)
         )
         .apply(i, (r, combo, buff, debuff, hidden) -> new Card(r, (String)combo.orElse(null), (String)buff.orElse(null), (String)debuff.orElse(null), hidden))
   );
   static final Codec<RunState.AppliedCard> APPLIED = RecordCodecBuilder.create(
      i -> i.group(
            RARITY.fieldOf("rarity").forGetter(RunState.AppliedCard::rarity),
            Codec.STRING.optionalFieldOf("combo").forGetter(c -> Optional.ofNullable(c.comboId())),
            Codec.STRING.optionalFieldOf("buff").forGetter(c -> Optional.ofNullable(c.buffId())),
            Codec.STRING.optionalFieldOf("debuff").forGetter(c -> Optional.ofNullable(c.debuffId())),
            Codec.INT.optionalFieldOf("pick", 0).forGetter(RunState.AppliedCard::pickIndex)
         )
         .apply(
            i,
            (r, combo, buff, debuff, pick) -> new RunState.AppliedCard(
               r, (String)combo.orElse(null), (String)buff.orElse(null), (String)debuff.orElse(null), pick
            )
         )
   );
   static final Codec<RunState.PendingPick> PENDING = RecordCodecBuilder.create(
      i -> i.group(
            Codec.STRING.optionalFieldOf("source", "unknown").forGetter(RunState.PendingPick::source),
            RARITY.optionalFieldOf("minimum", Rarity.COMMON).forGetter(RunState.PendingPick::minimum)
         )
         .apply(i, RunState.PendingPick::new)
   );
   static final Codec<RunState.OpenPick> OPEN = RecordCodecBuilder.create(
      i -> i.group(
            Codec.INT.fieldOf("pick").forGetter(RunState.OpenPick::pickIndex),
            Codec.STRING.optionalFieldOf("source", "unknown").forGetter(RunState.OpenPick::source),
            RARITY.optionalFieldOf("minimum", Rarity.COMMON).forGetter(RunState.OpenPick::minimum),
            CARD.listOf().fieldOf("cards").forGetter(RunState.OpenPick::cards),
            Codec.INT.optionalFieldOf("rerolls_used", 0).forGetter(RunState.OpenPick::rerollsUsed)
         )
         .apply(i, RunState.OpenPick::new)
   );
   static final Codec<PityState> PITY = RecordCodecBuilder.create(
      i -> i.group(
            Codec.INT.optionalFieldOf("uncommon", 0).forGetter(PityState::uncommon),
            Codec.INT.optionalFieldOf("rare", 0).forGetter(PityState::rare),
            Codec.INT.optionalFieldOf("epic", 0).forGetter(PityState::epic),
            Codec.INT.optionalFieldOf("legendary", 0).forGetter(PityState::legendary)
         )
         .apply(i, PityState::new)
   );
   public static final Codec<RunState> CODEC = RunStateCodec.Snapshot.CODEC.xmap(RunStateCodec.Snapshot::toState, RunStateCodec.Snapshot::from);

   private RunStateCodec() {
   }

   private record Cards(List<String> usedLegendaries, List<RunState.AppliedCard> applied, Map<String, Long> scaling) {
      static final Codec<RunStateCodec.Cards> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               Codec.STRING.listOf().optionalFieldOf("used_legendaries", List.of()).forGetter(RunStateCodec.Cards::usedLegendaries),
               RunStateCodec.APPLIED.listOf().optionalFieldOf("applied", List.of()).forGetter(RunStateCodec.Cards::applied),
               Codec.unboundedMap(Codec.STRING, Codec.LONG).optionalFieldOf("scaling_counters", Map.of()).forGetter(RunStateCodec.Cards::scaling)
            )
            .apply(i, RunStateCodec.Cards::new)
      );
   }

   private record Core(int schema, Optional<Long> seed, int pickIndex, double progress, List<String> milestones, boolean completed, List<String> congratulated) {
      static final Codec<RunStateCodec.Core> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               Codec.INT.optionalFieldOf("schema", 1).forGetter(RunStateCodec.Core::schema),
               Codec.LONG.optionalFieldOf("seed").forGetter(RunStateCodec.Core::seed),
               Codec.INT.optionalFieldOf("pick_index", 0).forGetter(RunStateCodec.Core::pickIndex),
               Codec.DOUBLE.optionalFieldOf("progress", 0.0).forGetter(RunStateCodec.Core::progress),
               Codec.STRING.listOf().optionalFieldOf("milestones", List.of()).forGetter(RunStateCodec.Core::milestones),
               Codec.BOOL.optionalFieldOf("completed", false).forGetter(RunStateCodec.Core::completed),
               Codec.STRING.listOf().optionalFieldOf("congratulated", List.of()).forGetter(RunStateCodec.Core::congratulated)
            )
            .apply(i, RunStateCodec.Core::new)
      );
   }

   private record Economy(boolean initialised, int pool, int grantedByTime, int usedThisPick, PityState pity) {
      static final Codec<RunStateCodec.Economy> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               Codec.BOOL.optionalFieldOf("initialised", false).forGetter(RunStateCodec.Economy::initialised),
               Codec.INT.optionalFieldOf("reroll_pool", 0).forGetter(RunStateCodec.Economy::pool),
               Codec.INT.optionalFieldOf("rerolls_granted_by_time", 0).forGetter(RunStateCodec.Economy::grantedByTime),
               Codec.INT.optionalFieldOf("rerolls_used_this_pick", 0).forGetter(RunStateCodec.Economy::usedThisPick),
               RunStateCodec.PITY.optionalFieldOf("pity", PityState.ZERO).forGetter(RunStateCodec.Economy::pity)
            )
            .apply(i, RunStateCodec.Economy::new)
      );
   }

   private record Queue(List<RunState.PendingPick> pending, Optional<RunState.OpenPick> open) {
      static final Codec<RunStateCodec.Queue> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               RunStateCodec.PENDING.listOf().optionalFieldOf("pending", List.of()).forGetter(RunStateCodec.Queue::pending),
               RunStateCodec.OPEN.optionalFieldOf("open").forGetter(RunStateCodec.Queue::open)
            )
            .apply(i, RunStateCodec.Queue::new)
      );
   }

   private record Snapshot(
      RunStateCodec.Core core, RunStateCodec.Timers timers, RunStateCodec.Economy economy, RunStateCodec.Cards cards, RunStateCodec.Queue queue
   ) {
      static final Codec<RunStateCodec.Snapshot> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               RunStateCodec.Core.CODEC
                  .optionalFieldOf("core", new RunStateCodec.Core(1, Optional.empty(), 0, 0.0, List.of(), false, List.of()))
                  .forGetter(RunStateCodec.Snapshot::core),
               RunStateCodec.Timers.CODEC.optionalFieldOf("timers", new RunStateCodec.Timers(0L, -1L, -1L, 0L)).forGetter(RunStateCodec.Snapshot::timers),
               RunStateCodec.Economy.CODEC
                  .optionalFieldOf("economy", new RunStateCodec.Economy(false, 0, 0, 0, PityState.ZERO))
                  .forGetter(RunStateCodec.Snapshot::economy),
               RunStateCodec.Cards.CODEC
                  .optionalFieldOf("cards", new RunStateCodec.Cards(List.of(), List.of(), Map.of()))
                  .forGetter(RunStateCodec.Snapshot::cards),
               RunStateCodec.Queue.CODEC
                  .optionalFieldOf("queue", new RunStateCodec.Queue(List.of(), Optional.empty()))
                  .forGetter(RunStateCodec.Snapshot::queue)
            )
            .apply(i, RunStateCodec.Snapshot::new)
      );

      static RunStateCodec.Snapshot from(RunState s) {
         return new RunStateCodec.Snapshot(
            new RunStateCodec.Core(
               1, Optional.ofNullable(s.seed()), s.pickIndex(), s.progress(), List.copyOf(s.milestones()), s.runCompleted(), List.copyOf(s.congratulated())
            ),
            new RunStateCodec.Timers(s.playtimeTicks(), s.intervalTicksRemaining(), s.lastActionPickTick(), s.nextOpenTick()),
            new RunStateCodec.Economy(s.economyInitialised(), s.rerollPool(), s.rerollsGrantedByTime(), s.rerollsUsedThisPick(), s.pity()),
            new RunStateCodec.Cards(List.copyOf(s.usedLegendaries()), List.copyOf(s.applied()), Map.copyOf(s.scalingCounters())),
            new RunStateCodec.Queue(List.copyOf(s.queue()), Optional.ofNullable(s.openPick()))
         );
      }

      RunState toState() {
         RunState s = new RunState();
         Set<String> milestones = new LinkedHashSet<>(this.core.milestones());
         s.load(
            this.core.seed().orElse(null),
            this.core.pickIndex(),
            this.core.progress(),
            milestones,
            this.core.completed(),
            this.economy.pity(),
            this.economy.initialised(),
            this.economy.pool(),
            this.economy.grantedByTime(),
            this.economy.usedThisPick(),
            this.timers.playtime(),
            this.timers.intervalRemaining(),
            this.timers.lastAction(),
            this.timers.nextOpen(),
            new LinkedHashSet<>(this.core.congratulated()),
            new LinkedHashSet<>(this.cards.usedLegendaries()),
            this.cards.applied(),
            this.cards.scaling(),
            this.queue.pending(),
            this.queue.open().orElse(null)
         );
         return s;
      }
   }

   private record Timers(long playtime, long intervalRemaining, long lastAction, long nextOpen) {
      static final Codec<RunStateCodec.Timers> CODEC = RecordCodecBuilder.create(
         i -> i.group(
               Codec.LONG.optionalFieldOf("playtime_ticks", 0L).forGetter(RunStateCodec.Timers::playtime),
               Codec.LONG.optionalFieldOf("interval_remaining_ticks", -1L).forGetter(RunStateCodec.Timers::intervalRemaining),
               Codec.LONG.optionalFieldOf("last_action_pick_tick", -1L).forGetter(RunStateCodec.Timers::lastAction),
               Codec.LONG.optionalFieldOf("next_open_tick", 0L).forGetter(RunStateCodec.Timers::nextOpen)
            )
            .apply(i, RunStateCodec.Timers::new)
      );
   }
}
