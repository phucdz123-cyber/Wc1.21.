package dev.hungg.config;

import dev.hungg.core.GenerationConfig;
import dev.hungg.core.Rarity;
import dev.hungg.core.RarityTable;
import dev.hungg.data.Category;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public record WildcardsConfig(
   int intervalMinSeconds,
   int intervalMaxSeconds,
   double netherIntervalMultiplier,
   double endIntervalMultiplier,
   int actionCooldownSeconds,
   Map<String, Double> actionChances,
   WildcardsConfig.MultiplayerScale multiplayer,
   int queueCap,
   int nextPickDelayTicks,
   int voteSeconds,
   int rerollStart,
   int rerollRegenMinutes,
   int rerollOnNether,
   int rerollOnEnd,
   int rerollCap,
   Map<Rarity, Integer> pityThresholds,
   List<RarityTable.Anchor> rarityAnchors,
   Map<String, Double> milestoneProgress,
   Map<String, List<Rarity>> milestoneGuarantees,
   Set<String> disabledModifiers,
   Set<Category> disabledCategories,
   double hideChanceMultiplier,
   String language
) {
   public static final String START = "start";
   public static final String FIRST_DIAMOND = "first_diamond";
   public static final String ENTER_NETHER = "enter_nether";
   public static final String ENTER_FORTRESS_OR_BASTION = "enter_fortress_or_bastion";
   public static final String ENTER_STRONGHOLD_PORTAL_ROOM = "enter_stronghold_portal_room";
   public static final String ENTER_END = "enter_end";

   public WildcardsConfig {
      actionChances = Map.copyOf(actionChances);
      pityThresholds = Map.copyOf(pityThresholds);
      rarityAnchors = List.copyOf(rarityAnchors);
      milestoneProgress = Map.copyOf(milestoneProgress);
      milestoneGuarantees = Map.copyOf(milestoneGuarantees);
      disabledModifiers = Set.copyOf(disabledModifiers);
      disabledCategories = Set.copyOf(disabledCategories);
   }

   public static WildcardsConfig defaults() {
      Map<String, Double> progress = new LinkedHashMap<>();
      progress.put("start", 0.0);
      progress.put("first_diamond", 0.25);
      progress.put("enter_nether", 0.5);
      progress.put("enter_fortress_or_bastion", 0.65);
      progress.put("enter_stronghold_portal_room", 0.85);
      progress.put("enter_end", 1.0);
      Map<String, List<Rarity>> guarantees = new LinkedHashMap<>();
      guarantees.put("first_diamond", List.of(Rarity.RARE, Rarity.RARE));
      guarantees.put("enter_nether", List.of(Rarity.EPIC, Rarity.EPIC, Rarity.RARE));
      guarantees.put("enter_fortress_or_bastion", List.of(Rarity.EPIC));
      guarantees.put("enter_stronghold_portal_room", List.of(Rarity.EPIC, Rarity.RARE, Rarity.RARE));
      guarantees.put("enter_end", List.of(Rarity.LEGENDARY, Rarity.LEGENDARY, Rarity.LEGENDARY));
      Map<String, Double> actions = new LinkedHashMap<>();
      actions.put("block_break", 0.005);
      actions.put("mob_kill", 0.01);
      actions.put("villager_trade", 0.008);
      actions.put("advancement", 0.025);
      return new WildcardsConfig(
         120,
         240,
         1.25,
         1.5,
         60,
         actions,
         WildcardsConfig.MultiplayerScale.defaults(),
         3,
         40,
         30,
         3,
         2,
         5,
         5,
         15,
         GenerationConfig.defaults().pityThresholds(),
         RarityTable.defaults().anchors(),
         progress,
         guarantees,
         Set.of(),
         Set.of(),
         1.0,
         ""
      );
   }

   public WildcardsConfig adjusted(SystemAdjust a) {
      if (a != null && !a.isNone()) {
         List<RarityTable.Anchor> anchors = new ArrayList<>();
         double scale = Math.max(0.05, 1.0 + a.rarityBoost());

         for (RarityTable.Anchor anchor : this.rarityAnchors) {
            RarityTable.Chances c = anchor.chances();
            anchors.add(
               new RarityTable.Anchor(
                  anchor.progress(),
                  new RarityTable.Chances(
                     Math.min(0.95, c.legendary() * scale),
                     Math.min(0.95, c.epic() * scale),
                     Math.min(0.95, c.rare() * scale),
                     Math.min(0.95, c.uncommon() * Math.sqrt(scale))
                  )
               )
            );
         }

         Map<Rarity, Integer> pity = new LinkedHashMap<>();
         this.pityThresholds.forEach((r, v) -> pity.put(r, v <= 0 ? v : Math.max(1, v + a.pityDelta())));
         double interval = Math.max(0.1, 1.0 + a.intervalDelta());
         return new WildcardsConfig(
            Math.max(10, (int)Math.round(this.intervalMinSeconds * interval)),
            Math.max(10, (int)Math.round(this.intervalMaxSeconds * interval)),
            this.netherIntervalMultiplier,
            this.endIntervalMultiplier,
            this.actionCooldownSeconds,
            this.actionChances,
            this.multiplayer,
            this.queueCap,
            this.nextPickDelayTicks,
            Math.max(5, this.voteSeconds + a.voteSecondsDelta()),
            this.rerollStart,
            this.rerollRegenMinutes,
            this.rerollOnNether,
            this.rerollOnEnd,
            Math.max(1, this.rerollCap + a.rerollCapDelta()),
            pity,
            anchors,
            this.milestoneProgress,
            this.milestoneGuarantees,
            this.disabledModifiers,
            this.disabledCategories,
            this.hideChanceMultiplier,
            this.language
         );
      } else {
         return this;
      }
   }

   public WildcardsConfig withInterval(int minSeconds, int maxSeconds) {
      return new WildcardsConfig(
         minSeconds,
         maxSeconds,
         this.netherIntervalMultiplier,
         this.endIntervalMultiplier,
         this.actionCooldownSeconds,
         this.actionChances,
         this.multiplayer,
         this.queueCap,
         this.nextPickDelayTicks,
         this.voteSeconds,
         this.rerollStart,
         this.rerollRegenMinutes,
         this.rerollOnNether,
         this.rerollOnEnd,
         this.rerollCap,
         this.pityThresholds,
         this.rarityAnchors,
         this.milestoneProgress,
         this.milestoneGuarantees,
         this.disabledModifiers,
         this.disabledCategories,
         this.hideChanceMultiplier,
         this.language
      );
   }

   public WildcardsConfig withVoteSeconds(int seconds) {
      return new WildcardsConfig(
         this.intervalMinSeconds,
         this.intervalMaxSeconds,
         this.netherIntervalMultiplier,
         this.endIntervalMultiplier,
         this.actionCooldownSeconds,
         this.actionChances,
         this.multiplayer,
         this.queueCap,
         this.nextPickDelayTicks,
         seconds,
         this.rerollStart,
         this.rerollRegenMinutes,
         this.rerollOnNether,
         this.rerollOnEnd,
         this.rerollCap,
         this.pityThresholds,
         this.rarityAnchors,
         this.milestoneProgress,
         this.milestoneGuarantees,
         this.disabledModifiers,
         this.disabledCategories,
         this.hideChanceMultiplier,
         this.language
      );
   }

   public WildcardsConfig withActionCooldown(int seconds) {
      return new WildcardsConfig(
         this.intervalMinSeconds,
         this.intervalMaxSeconds,
         this.netherIntervalMultiplier,
         this.endIntervalMultiplier,
         seconds,
         this.actionChances,
         this.multiplayer,
         this.queueCap,
         this.nextPickDelayTicks,
         this.voteSeconds,
         this.rerollStart,
         this.rerollRegenMinutes,
         this.rerollOnNether,
         this.rerollOnEnd,
         this.rerollCap,
         this.pityThresholds,
         this.rarityAnchors,
         this.milestoneProgress,
         this.milestoneGuarantees,
         this.disabledModifiers,
         this.disabledCategories,
         this.hideChanceMultiplier,
         this.language
      );
   }

   public WildcardsConfig forMultiplayer() {
      Map<String, Double> chances = new LinkedHashMap<>();
      this.actionChances.forEach((k, v) -> chances.put(k, Math.min(1.0, v * this.multiplayer.actionChance())));
      return new WildcardsConfig(
         (int)Math.round(this.intervalMinSeconds * this.multiplayer.interval()),
         (int)Math.round(this.intervalMaxSeconds * this.multiplayer.interval()),
         this.netherIntervalMultiplier,
         this.endIntervalMultiplier,
         (int)Math.round(this.actionCooldownSeconds * this.multiplayer.cooldown()),
         chances,
         this.multiplayer,
         this.queueCap,
         this.nextPickDelayTicks,
         this.voteSeconds,
         this.rerollStart,
         this.rerollRegenMinutes,
         this.rerollOnNether,
         this.rerollOnEnd,
         this.rerollCap,
         this.pityThresholds,
         this.rarityAnchors,
         this.milestoneProgress,
         this.milestoneGuarantees,
         this.disabledModifiers,
         this.disabledCategories,
         this.hideChanceMultiplier,
         this.language
      );
   }

   public WildcardsConfig withDisabled(Set<String> modifiers, Set<Category> categories) {
      return new WildcardsConfig(
         this.intervalMinSeconds,
         this.intervalMaxSeconds,
         this.netherIntervalMultiplier,
         this.endIntervalMultiplier,
         this.actionCooldownSeconds,
         this.actionChances,
         this.multiplayer,
         this.queueCap,
         this.nextPickDelayTicks,
         this.voteSeconds,
         this.rerollStart,
         this.rerollRegenMinutes,
         this.rerollOnNether,
         this.rerollOnEnd,
         this.rerollCap,
         this.pityThresholds,
         this.rarityAnchors,
         this.milestoneProgress,
         this.milestoneGuarantees,
         modifiers,
         categories,
         this.hideChanceMultiplier,
         this.language
      );
   }

   public GenerationConfig toGenerationConfig() {
      return new GenerationConfig(new RarityTable(this.rarityAnchors), this.pityThresholds, this.hideChanceMultiplier);
   }

   public double progressFor(String milestone) {
      return this.milestoneProgress.getOrDefault(milestone, 0.0);
   }

   public List<Rarity> floorsFor(String milestone) {
      return this.milestoneGuarantees.getOrDefault(milestone, List.of()).stream().sorted(Comparator.reverseOrder()).toList();
   }

   public Rarity guaranteeFor(String milestone) {
      List<Rarity> floors = this.floorsFor(milestone);
      return floors.isEmpty() ? Rarity.COMMON : floors.get(0);
   }

   public record MultiplayerScale(double interval, double actionChance, double cooldown) {
      public static WildcardsConfig.MultiplayerScale defaults() {
         return new WildcardsConfig.MultiplayerScale(1.5, 0.5, 2.0);
      }
   }
}
