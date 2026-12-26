package dev.hungg.command;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import dev.hungg.core.CardPool;
import dev.hungg.core.Rarity;
import dev.hungg.data.Category;
import dev.hungg.data.ContentRegistry;
import dev.hungg.data.DataProblems;
import dev.hungg.data.LangKeys;
import dev.hungg.data.LegendaryCombo;
import dev.hungg.data.ModifierDefinition;
import dev.hungg.data.Polarity;
import dev.hungg.data.Stacking;
import dev.hungg.data.WildcardsData;
import dev.hungg.effect.EffectManager;
import dev.hungg.effect.WorldCurse;
import dev.hungg.network.PickNetwork;
import dev.hungg.state.PendingSeed;
import dev.hungg.state.RunState;
import dev.hungg.trigger.PickEngine;
import dev.hungg.trigger.Triggers;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

public final class WildcardsCommand {
   private static final List<String> MILESTONES = List.of(
      "start", "first_diamond", "enter_nether", "enter_fortress_or_bastion", "enter_stronghold_portal_room", "enter_end"
   );
   private static final List<String> RARITIES = List.of("common", "uncommon", "rare", "epic", "legendary");

   private WildcardsCommand() {
   }

   public static void register() {
      CommandRegistrationCallback.EVENT.register((CommandRegistrationCallback)(dispatcher, buildContext, selection) -> dispatcher.register(root()));
   }

   private static LiteralArgumentBuilder<CommandSourceStack> op(LiteralArgumentBuilder<CommandSourceStack> node) {
      return (LiteralArgumentBuilder<CommandSourceStack>)node.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS));
   }

   private static LiteralArgumentBuilder<CommandSourceStack> root() {
      return (LiteralArgumentBuilder<CommandSourceStack>)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                                                            "wildcards"
                                                         )
                                                         .then(
                                                            Commands.literal("pick")
                                                               .then(
                                                                  Commands.argument("slot", IntegerArgumentType.integer(1, 3)).executes(WildcardsCommand::pick)
                                                               )
                                                         ))
                                                      .then(
                                                         ((LiteralArgumentBuilder)Commands.literal("reroll")
                                                               .then(
                                                                  Commands.argument("slot", IntegerArgumentType.integer(1, 3))
                                                                     .executes(WildcardsCommand::reroll)
                                                               ))
                                                            .then(
                                                               op(Commands.literal("add"))
                                                                  .then(
                                                                     Commands.argument("n", IntegerArgumentType.integer(1, 1000))
                                                                        .executes(WildcardsCommand::rerollAdd)
                                                                  )
                                                            )
                                                      ))
                                                   .then(
                                                      op(Commands.literal("give"))
                                                         .then(
                                                            ((RequiredArgumentBuilder)Commands.argument("id", IdentifierArgument.id())
                                                                  .suggests((context, builder) -> SharedSuggestionProvider.suggest(allIds(), builder))
                                                                  .executes(context -> give(context, null)))
                                                               .then(
                                                                  Commands.argument("rarity", StringArgumentType.word())
                                                                     .suggests(
                                                                        (context, builder) -> SharedSuggestionProvider.suggest(RARITIES.subList(0, 4), builder)
                                                                     )
                                                                     .executes(context -> give(context, StringArgumentType.getString(context, "rarity")))
                                                               )
                                                         )
                                                   ))
                                                .then(
                                                   ((LiteralArgumentBuilder)op(Commands.literal("list"))
                                                         .then(Commands.literal("active").executes(WildcardsCommand::listActive)))
                                                      .then(Commands.literal("pool").executes(WildcardsCommand::listPool))
                                                ))
                                             .then(op(Commands.literal("reset")).executes(WildcardsCommand::reset)))
                                          .then(
                                             ((LiteralArgumentBuilder)op(Commands.literal("trigger")).executes(context -> trigger(context, Rarity.COMMON)))
                                                .then(
                                                   Commands.argument("rarity", StringArgumentType.word())
                                                      .suggests((context, builder) -> SharedSuggestionProvider.suggest(RARITIES, builder))
                                                      .executes(context -> trigger(context, parseRarity(StringArgumentType.getString(context, "rarity"))))
                                                )
                                          ))
                                       .then(op(Commands.literal("queue")).executes(WildcardsCommand::queue)))
                                    .then(
                                       ((LiteralArgumentBuilder)((LiteralArgumentBuilder)op(Commands.literal("bar"))
                                                .executes(context -> timerBar(context, null)))
                                             .then(Commands.literal("on").executes(context -> timerBar(context, true))))
                                          .then(Commands.literal("off").executes(context -> timerBar(context, false)))
                                    ))
                                 .then(
                                    ((LiteralArgumentBuilder)op(Commands.literal("seed")).executes(context -> seed(context, null)))
                                       .then(
                                          Commands.argument("value", StringArgumentType.greedyString())
                                             .executes(context -> seed(context, StringArgumentType.getString(context, "value")))
                                       )
                                 ))
                              .then(
                                 op(Commands.literal("interval"))
                                    .then(
                                       Commands.argument("min", DoubleArgumentType.doubleArg(0.05, 1440.0))
                                          .then(Commands.argument("max", DoubleArgumentType.doubleArg(0.05, 1440.0)).executes(WildcardsCommand::interval))
                                    )
                              ))
                           .then(
                              op(Commands.literal("vote"))
                                 .then(Commands.argument("seconds", IntegerArgumentType.integer(5, 600)).executes(WildcardsCommand::voteTime))
                           ))
                        .then(
                           op(Commands.literal("cooldown"))
                              .then(Commands.argument("seconds", IntegerArgumentType.integer(0, 3600)).executes(WildcardsCommand::actionCooldown))
                        ))
                     .then(
                        op(Commands.literal("progress"))
                           .then(
                              Commands.literal("set").then(Commands.argument("p", DoubleArgumentType.doubleArg(0.0, 1.0)).executes(WildcardsCommand::progress))
                           )
                     ))
                  .then(
                     op(Commands.literal("enable"))
                        .then(
                           Commands.argument("target", StringArgumentType.greedyString())
                              .suggests((context, builder) -> SharedSuggestionProvider.suggest(targets(), builder))
                              .executes(context -> setEnabled(context, true))
                        )
                  ))
               .then(
                  op(Commands.literal("disable"))
                     .then(
                        Commands.argument("target", StringArgumentType.greedyString())
                           .suggests((context, builder) -> SharedSuggestionProvider.suggest(targets(), builder))
                           .executes(context -> setEnabled(context, false))
                     )
               ))
            .then(
               op(Commands.literal("milestone"))
                  .then(
                     Commands.argument("id", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(MILESTONES, builder))
                        .executes(WildcardsCommand::milestone)
                  )
            ))
         .then(op(Commands.literal("config")).then(Commands.literal("reload").executes(WildcardsCommand::configReload)));
   }

   private static Rarity parseRarity(String text) {
      try {
         return Rarity.valueOf(text.toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException e) {
         return null;
      }
   }

   private static List<String> allIds() {
      ContentRegistry content = WildcardsData.content();
      List<String> ids = new ArrayList<>();
      content.modifiers().forEach(m -> ids.add(m.id()));
      content.combos().forEach(c -> ids.add(c.id()));
      return ids;
   }

   private static List<String> targets() {
      List<String> out = allIds();

      for (Category c : Category.values()) {
         out.add(c.name().toLowerCase(Locale.ROOT));
      }

      return out;
   }

   private static Triggers triggers(CommandSourceStack source) {
      Triggers t = Triggers.current();
      if (t == null) {
         source.sendFailure(Component.translatable("wildcards.command.not_running"));
      }

      return t;
   }

   private static int pick(CommandContext<CommandSourceStack> context) {
      Triggers t = triggers((CommandSourceStack)context.getSource());
      if (t == null) {
         return 0;
      }

      ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
      int slot = IntegerArgumentType.getInteger(context, "slot") - 1;
      PickEngine.Outcome outcome = player == null ? t.engine().choose(slot) : t.engine().vote(player.getUUID(), slot);
      return report((CommandSourceStack)context.getSource(), outcome);
   }

   private static int reroll(CommandContext<CommandSourceStack> context) {
      Triggers t = triggers((CommandSourceStack)context.getSource());
      if (t == null) {
         return 0;
      } else {
         PickEngine.Outcome outcome = t.engine().reroll(IntegerArgumentType.getInteger(context, "slot") - 1);
         if (outcome == PickEngine.Outcome.OK) {
            int left = t.engine().run().rerollPool();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable("wildcards.command.reroll.success", new Object[]{left}), true);
            return 1;
         } else {
            return report((CommandSourceStack)context.getSource(), outcome);
         }
      }
   }

   private static int report(CommandSourceStack source, PickEngine.Outcome outcome) {
      switch (outcome) {
         case OK:
            return 1;
         case NO_OPEN_PICK:
            source.sendFailure(Component.translatable("wildcards.command.pick.none"));
            break;
         case BAD_SLOT:
            source.sendFailure(Component.translatable("wildcards.command.pick.bad_slot"));
            break;
         case NO_REROLLS:
            source.sendFailure(Component.translatable("wildcards.command.reroll.none"));
            break;
         case GENERATION_FAILED:
            source.sendFailure(Component.translatable("wildcards.command.reroll.failed"));
      }

      return 0;
   }

   private static int rerollAdd(CommandContext<CommandSourceStack> context) {
      Triggers t = triggers((CommandSourceStack)context.getSource());
      if (t == null) {
         return 0;
      }

      RunState run = t.engine().run();
      int n = IntegerArgumentType.getInteger(context, "n");
      run.setRerollPool(run.rerollPool() + n);
      PickNetwork.syncAll();
      ((CommandSourceStack)context.getSource())
         .sendSuccess(() -> Component.translatable("wildcards.command.reroll.added", new Object[]{n, run.rerollPool()}), true);
      return 1;
   }

   private static int trigger(CommandContext<CommandSourceStack> context, Rarity minimum) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      Triggers t = triggers(source);
      if (t == null) {
         return 0;
      } else if (minimum == null) {
         source.sendFailure(Component.translatable("wildcards.command.give.bad_rarity", new Object[]{"?", "?"}));
         return 0;
      } else {
         t.engine().enqueueForced("command", minimum);
         source.sendSuccess(() -> Component.translatable("wildcards.command.trigger.success"), true);
         return 1;
      }
   }

   private static int queue(CommandContext<CommandSourceStack> context) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      Triggers t = triggers(source);
      if (t == null) {
         return 0;
      }

      RunState run = t.engine().run();
      source.sendSuccess(
         () -> Component.translatable(
            "wildcards.command.queue.header",
            new Object[]{
               run.queue().size(),
               run.openPick() == null
                  ? Component.translatable("wildcards.command.queue.no_open")
                  : Component.literal("#" + run.openPick().pickIndex() + " (" + run.openPick().source() + ")")
            }
         ),
         false
      );

      for (RunState.PendingPick p : run.queue()) {
         source.sendSuccess(() -> Component.literal(" - " + p.source() + " (min " + p.minimum().name().toLowerCase(Locale.ROOT) + ")"), false);
      }

      source.sendSuccess(
         () -> Component.translatable(
            "wildcards.command.queue.status",
            new Object[]{
               run.pickIndex(),
               run.rerollPool(),
               Math.round(run.progress() * 100.0),
               run.intervalTicksRemaining() < 0L ? "-" : String.valueOf(run.intervalTicksRemaining() / 20L)
            }
         ),
         false
      );
      return run.queue().size();
   }

   private static int milestone(CommandContext<CommandSourceStack> context) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      Triggers t = triggers(source);
      if (t == null) {
         return 0;
      } else {
         String id = StringArgumentType.getString(context, "id");
         if (t.engine().reachMilestone(id)) {
            source.sendSuccess(() -> Component.translatable("wildcards.command.milestone.success", new Object[]{id}), true);
            return 1;
         } else {
            source.sendFailure(Component.translatable("wildcards.command.milestone.already", new Object[]{id}));
            return 0;
         }
      }
   }

   private static int progress(CommandContext<CommandSourceStack> context) {
      Triggers t = triggers((CommandSourceStack)context.getSource());
      if (t == null) {
         return 0;
      }

      double p = DoubleArgumentType.getDouble(context, "p");
      t.engine().run().setProgress(p);
      ((CommandSourceStack)context.getSource())
         .sendSuccess(() -> Component.translatable("wildcards.command.progress.set", new Object[]{Math.round(p * 100.0)}), true);
      return 1;
   }

   private static int seed(CommandContext<CommandSourceStack> context, String value) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      Triggers t = triggers(source);
      if (t == null) {
         return 0;
      } else {
         RunState run = t.engine().run();
         if (value == null) {
            long seed = run.seedOrDerive(t.server().overworld().getSeed());
            source.sendSuccess(() -> Component.translatable("wildcards.command.seed.show", new Object[]{seed}), false);
            return 1;
         } else if (run.pickIndex() <= 0 && run.applied().isEmpty()) {
            long seed = PendingSeed.parse(value);
            run.setSeed(seed);
            source.sendSuccess(() -> Component.translatable("wildcards.command.seed.set", new Object[]{seed}), true);
            return 1;
         } else {
            source.sendFailure(Component.translatable("wildcards.command.seed.locked"));
            return 0;
         }
      }
   }

   private static int interval(CommandContext<CommandSourceStack> context) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      double min = DoubleArgumentType.getDouble(context, "min");
      double max = DoubleArgumentType.getDouble(context, "max");
      if (min > max) {
         source.sendFailure(Component.translatable("wildcards.command.interval.bad"));
         return 0;
      }

      String error = WildcardsData.update(c -> c.withInterval((int)Math.round(min * 60.0), (int)Math.round(max * 60.0)));
      source.sendSuccess(() -> Component.translatable("wildcards.command.interval.set", new Object[]{min, max}), true);
      if (error != null) {
         source.sendFailure(Component.translatable("wildcards.command.config.save_failed", new Object[]{error}));
      }

      return 1;
   }

   private static int voteTime(CommandContext<CommandSourceStack> context) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      int seconds = IntegerArgumentType.getInteger(context, "seconds");
      String error = WildcardsData.update(c -> c.withVoteSeconds(seconds));
      source.sendSuccess(() -> Component.translatable("wildcards.command.vote.set", new Object[]{seconds}), true);
      if (error != null) {
         source.sendFailure(Component.translatable("wildcards.command.config.save_failed", new Object[]{error}));
      }

      return 1;
   }

   private static int actionCooldown(CommandContext<CommandSourceStack> context) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      int seconds = IntegerArgumentType.getInteger(context, "seconds");
      String error = WildcardsData.update(c -> c.withActionCooldown(seconds));
      source.sendSuccess(() -> Component.translatable("wildcards.command.cooldown.set", new Object[]{seconds}), true);
      if (error != null) {
         source.sendFailure(Component.translatable("wildcards.command.config.save_failed", new Object[]{error}));
      }

      return 1;
   }

   private static int setEnabled(CommandContext<CommandSourceStack> context, boolean enable) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      String target = StringArgumentType.getString(context, "target").trim().toLowerCase(Locale.ROOT);
      Category category = null;

      for (Category c : Category.values()) {
         if (c.name().toLowerCase(Locale.ROOT).equals(target)) {
            category = c;
         }
      }

      String id = target.indexOf(58) < 0 ? "wildcards:" + target : target;
      ContentRegistry content = WildcardsData.content();
      boolean known = category != null || content.modifier(id).isPresent() || content.combo(id).isPresent();
      if (!known) {
         source.sendFailure(Component.translatable("wildcards.command.enable.unknown", new Object[]{target}));
         return 0;
      }

      Category chosenCategory = category;
      String error = WildcardsData.update(c -> {
         Set<String> ids = new LinkedHashSet<>(c.disabledModifiers());
         Set<Category> cats = new LinkedHashSet<>(c.disabledCategories());
         if (chosenCategory != null) {
            if (enable) {
               cats.remove(chosenCategory);
            } else {
               cats.add(chosenCategory);
            }
         } else if (enable) {
            ids.remove(id);
         } else {
            ids.add(id);
         }

         return c.withDisabled(ids, cats);
      });
      source.sendSuccess(
         () -> Component.translatable(enable ? "wildcards.command.enable.success" : "wildcards.command.disable.success", new Object[]{target}), true
      );
      if (error != null) {
         source.sendFailure(Component.translatable("wildcards.command.config.save_failed", new Object[]{error}));
      }

      return 1;
   }

   private static int configReload(CommandContext<CommandSourceStack> context) {
      DataProblems problems = WildcardsData.reloadConfig();
      ((CommandSourceStack)context.getSource())
         .sendSuccess(() -> Component.translatable("wildcards.command.config.reloaded", new Object[]{problems.errors().size()}), true);
      return 1;
   }

   private static int give(CommandContext<CommandSourceStack> context, String rarityText) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      EffectManager manager = EffectManager.current();
      if (manager == null) {
         source.sendFailure(Component.translatable("wildcards.command.not_running"));
         return 0;
      }

      Identifier parsed = IdentifierArgument.getId(context, "id");
      String id = parsed.toString();
      RunState run = manager.run();
      ContentRegistry content = WildcardsData.content();
      ModifierDefinition modifier = content.modifier(id).orElse(null);
      if (modifier != null) {
         Rarity rarity = modifier.tiers().get(0).rarity();
         if (rarityText != null) {
            rarity = parseRarity(rarityText);
         }

         Rarity chosen = rarity;
         if (chosen == null || modifier.tiers().stream().noneMatch(t -> t.rarity() == chosen)) {
            source.sendFailure(
               Component.translatable("wildcards.command.give.bad_rarity", new Object[]{Component.translatable(LangKeys.modifierName(id)), rarityText})
            );
            return 0;
         } else if (modifier.stacking() == Stacking.UNIQUE && run.takenIds().contains(id)) {
            source.sendFailure(Component.translatable("wildcards.command.give.already", new Object[]{Component.translatable(LangKeys.modifierName(id))}));
            return 0;
         } else {
            boolean buff = modifier.polarity() == Polarity.BUFF;
            run.applyCard(new RunState.AppliedCard(chosen, null, buff ? id : null, buff ? null : id, -1));
            manager.rebuild();
            source.sendSuccess(
               () -> Component.translatable("wildcards.command.give.success", new Object[]{Component.translatable(LangKeys.modifierName(id))}), true
            );
            return 1;
         }
      } else {
         LegendaryCombo combo = content.combo(id).orElse(null);
         if (combo != null) {
            if (run.takenIds().contains(id)) {
               source.sendFailure(Component.translatable("wildcards.command.give.already", new Object[]{Component.translatable(combo.nameKey())}));
               return 0;
            } else {
               run.applyCard(new RunState.AppliedCard(Rarity.LEGENDARY, id, null, null, -1));
               manager.rebuild();
               source.sendSuccess(() -> Component.translatable("wildcards.command.give.success", new Object[]{Component.translatable(combo.nameKey())}), true);
               return 1;
            }
         } else {
            source.sendFailure(Component.translatable("wildcards.command.give.unknown", new Object[]{id}));
            return 0;
         }
      }
   }

   private static int listActive(CommandContext<CommandSourceStack> context) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      EffectManager manager = EffectManager.current();
      if (manager == null) {
         source.sendFailure(Component.translatable("wildcards.command.not_running"));
         return 0;
      }

      Map<String, Integer> active = manager.activeStacks();
      if (active.isEmpty()) {
         source.sendSuccess(() -> Component.translatable("wildcards.command.list.empty"), false);
         return 0;
      }

      ContentRegistry content = WildcardsData.content();
      source.sendSuccess(() -> Component.translatable("wildcards.command.list.header", new Object[]{active.size()}), false);

      for (Entry<String, Integer> entry : active.entrySet()) {
         String key = entry.getKey();
         String id = key.replaceAll("(/buff|/debuff)$", "");
         LegendaryCombo combo = content.combo(id).orElse(null);
         Component name = combo != null
            ? Component.translatable(combo.nameKey()).append(Component.literal(key.endsWith("/buff") ? " (+)" : " (-)"))
            : Component.translatable(LangKeys.modifierName(key));
         int stacks = entry.getValue();
         source.sendSuccess(() -> Component.literal(" - ").append(name).append(Component.literal(stacks > 1 ? " x" + stacks : "")), false);
      }

      int failed = manager.failedCount();
      if (failed > 0) {
         source.sendSuccess(() -> Component.translatable("wildcards.command.list.failed", new Object[]{failed}), false);
      }

      return active.size();
   }

   private static int listPool(CommandContext<CommandSourceStack> context) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      Triggers t = triggers(source);
      if (t == null) {
         return 0;
      }

      CardPool pool = t.pool();
      source.sendSuccess(() -> Component.translatable("wildcards.command.list.pool.header"), false);
      int total = 0;

      for (Rarity r : List.of(Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC)) {
         int buffs = pool.buffs(r).size();
         int debuffs = pool.debuffs(r).size();
         total += buffs + debuffs;
         source.sendSuccess(
            () -> Component.translatable(
               "wildcards.command.list.pool.line",
               new Object[]{Component.translatable("wildcards.rarity." + r.name().toLowerCase(Locale.ROOT)), buffs, debuffs}
            ),
            false
         );
      }

      int combos = pool.availableLegendaries().size();
      source.sendSuccess(() -> Component.translatable("wildcards.command.list.pool.combos", new Object[]{combos}), false);
      return total;
   }

   private static int timerBar(CommandContext<CommandSourceStack> context, Boolean on) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      Triggers triggers = Triggers.current();
      if (triggers == null) {
         source.sendFailure(Component.translatable("wildcards.command.not_running"));
         return 0;
      } else {
         boolean now = on != null ? on : !triggers.timerBarOn();
         triggers.setTimerBar(now);
         source.sendSuccess(() -> Component.translatable(now ? "wildcards.command.bar.on" : "wildcards.command.bar.off"), true);
         return 1;
      }
   }

   private static int reset(CommandContext<CommandSourceStack> context) {
      CommandSourceStack source = (CommandSourceStack)context.getSource();
      EffectManager manager = EffectManager.current();
      if (manager == null) {
         source.sendFailure(Component.translatable("wildcards.command.not_running"));
         return 0;
      } else {
         manager.run().reset();
         manager.rebuild();
         WorldCurse.refresh(source.getServer());
         PickNetwork.closeAll();
         PickNetwork.syncAll();
         source.sendSuccess(() -> Component.translatable("wildcards.command.reset.success"), true);
         return 1;
      }
   }
}
