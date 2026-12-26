/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.brigadier.arguments.ArgumentType
 *  com.mojang.brigadier.arguments.DoubleArgumentType
 *  com.mojang.brigadier.arguments.IntegerArgumentType
 *  com.mojang.brigadier.arguments.StringArgumentType
 *  com.mojang.brigadier.builder.LiteralArgumentBuilder
 *  com.mojang.brigadier.builder.RequiredArgumentBuilder
 *  com.mojang.brigadier.context.CommandContext
 *  com.mojang.brigadier.suggestion.SuggestionsBuilder
 *  net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback
 *  net.minecraft.commands.CommandSourceStack
 *  net.minecraft.commands.Commands
 *  net.minecraft.commands.SharedSuggestionProvider
 *  net.minecraft.commands.arguments.IdentifierArgument
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.server.permissions.PermissionCheck
 */
package dev.hungg.command;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import dev.hungg.config.WildcardsConfig;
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
import java.util.function.Predicate;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;

public final class WildcardsCommand {
    private static final List<String> MILESTONES = List.of("start", "first_diamond", "enter_nether", "enter_fortress_or_bastion", "enter_stronghold_portal_room", "enter_end");
    private static final List<String> RARITIES = List.of("common", "uncommon", "rare", "epic", "legendary");

    private WildcardsCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> dispatcher.register(WildcardsCommand.root()));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> op(LiteralArgumentBuilder<CommandSourceStack> node) {
        return (LiteralArgumentBuilder)node.requires((Predicate)Commands.hasPermission((PermissionCheck)Commands.LEVEL_GAMEMASTERS));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> root() {
        return (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal((String)"wildcards").then(Commands.literal((String)"pick").then(Commands.argument((String)"slot", (ArgumentType)IntegerArgumentType.integer((int)1, (int)3)).executes(WildcardsCommand::pick)))).then(((LiteralArgumentBuilder)Commands.literal((String)"reroll").then(Commands.argument((String)"slot", (ArgumentType)IntegerArgumentType.integer((int)1, (int)3)).executes(WildcardsCommand::reroll))).then(WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"add")).then(Commands.argument((String)"n", (ArgumentType)IntegerArgumentType.integer((int)1, (int)1000)).executes(WildcardsCommand::rerollAdd))))).then(WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"give")).then(((RequiredArgumentBuilder)Commands.argument((String)"id", (ArgumentType)IdentifierArgument.id()).suggests((context, builder) -> SharedSuggestionProvider.suggest(WildcardsCommand.allIds(), (SuggestionsBuilder)builder)).executes(context -> WildcardsCommand.give((CommandContext<CommandSourceStack>)context, null))).then(Commands.argument((String)"rarity", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> SharedSuggestionProvider.suggest(RARITIES.subList(0, 4), (SuggestionsBuilder)builder)).executes(context -> WildcardsCommand.give((CommandContext<CommandSourceStack>)context, StringArgumentType.getString((CommandContext)context, (String)"rarity"))))))).then(((LiteralArgumentBuilder)WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"list")).then(Commands.literal((String)"active").executes(WildcardsCommand::listActive))).then(Commands.literal((String)"pool").executes(WildcardsCommand::listPool)))).then(WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"reset")).executes(WildcardsCommand::reset))).then(((LiteralArgumentBuilder)WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"trigger")).executes(context -> WildcardsCommand.trigger((CommandContext<CommandSourceStack>)context, Rarity.COMMON))).then(Commands.argument((String)"rarity", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> SharedSuggestionProvider.suggest(RARITIES, (SuggestionsBuilder)builder)).executes(context -> WildcardsCommand.trigger((CommandContext<CommandSourceStack>)context, WildcardsCommand.parseRarity(StringArgumentType.getString((CommandContext)context, (String)"rarity"))))))).then(WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"queue")).executes(WildcardsCommand::queue))).then(((LiteralArgumentBuilder)((LiteralArgumentBuilder)WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"bar")).executes(context -> WildcardsCommand.timerBar((CommandContext<CommandSourceStack>)context, null))).then(Commands.literal((String)"on").executes(context -> WildcardsCommand.timerBar((CommandContext<CommandSourceStack>)context, true)))).then(Commands.literal((String)"off").executes(context -> WildcardsCommand.timerBar((CommandContext<CommandSourceStack>)context, false))))).then(((LiteralArgumentBuilder)WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"seed")).executes(context -> WildcardsCommand.seed((CommandContext<CommandSourceStack>)context, null))).then(Commands.argument((String)"value", (ArgumentType)StringArgumentType.greedyString()).executes(context -> WildcardsCommand.seed((CommandContext<CommandSourceStack>)context, StringArgumentType.getString((CommandContext)context, (String)"value")))))).then(WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"interval")).then(Commands.argument((String)"min", (ArgumentType)DoubleArgumentType.doubleArg((double)0.05, (double)1440.0)).then(Commands.argument((String)"max", (ArgumentType)DoubleArgumentType.doubleArg((double)0.05, (double)1440.0)).executes(WildcardsCommand::interval))))).then(WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"vote")).then(Commands.argument((String)"seconds", (ArgumentType)IntegerArgumentType.integer((int)5, (int)600)).executes(WildcardsCommand::voteTime)))).then(WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"cooldown")).then(Commands.argument((String)"seconds", (ArgumentType)IntegerArgumentType.integer((int)0, (int)3600)).executes(WildcardsCommand::actionCooldown)))).then(WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"progress")).then(Commands.literal((String)"set").then(Commands.argument((String)"p", (ArgumentType)DoubleArgumentType.doubleArg((double)0.0, (double)1.0)).executes(WildcardsCommand::progress))))).then(WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"enable")).then(Commands.argument((String)"target", (ArgumentType)StringArgumentType.greedyString()).suggests((context, builder) -> SharedSuggestionProvider.suggest(WildcardsCommand.targets(), (SuggestionsBuilder)builder)).executes(context -> WildcardsCommand.setEnabled((CommandContext<CommandSourceStack>)context, true))))).then(WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"disable")).then(Commands.argument((String)"target", (ArgumentType)StringArgumentType.greedyString()).suggests((context, builder) -> SharedSuggestionProvider.suggest(WildcardsCommand.targets(), (SuggestionsBuilder)builder)).executes(context -> WildcardsCommand.setEnabled((CommandContext<CommandSourceStack>)context, false))))).then(WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"milestone")).then(Commands.argument((String)"id", (ArgumentType)StringArgumentType.word()).suggests((context, builder) -> SharedSuggestionProvider.suggest(MILESTONES, (SuggestionsBuilder)builder)).executes(WildcardsCommand::milestone)))).then(WildcardsCommand.op((LiteralArgumentBuilder<CommandSourceStack>)Commands.literal((String)"config")).then(Commands.literal((String)"reload").executes(WildcardsCommand::configReload)));
    }

    private static Rarity parseRarity(String text) {
        try {
            return Rarity.valueOf(text.toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static List<String> allIds() {
        ContentRegistry content = WildcardsData.content();
        ArrayList<String> ids = new ArrayList<String>();
        content.modifiers().forEach(m -> ids.add(m.id()));
        content.combos().forEach(c -> ids.add(c.id()));
        return ids;
    }

    private static List<String> targets() {
        List<String> out = WildcardsCommand.allIds();
        for (Category c : Category.values()) {
            out.add(c.name().toLowerCase(Locale.ROOT));
        }
        return out;
    }

    private static Triggers triggers(CommandSourceStack source) {
        Triggers t = Triggers.current();
        if (t == null) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.not_running"));
        }
        return t;
    }

    private static int pick(CommandContext<CommandSourceStack> context) {
        Triggers t = WildcardsCommand.triggers((CommandSourceStack)context.getSource());
        if (t == null) {
            return 0;
        }
        ServerPlayer player = ((CommandSourceStack)context.getSource()).getPlayer();
        int slot = IntegerArgumentType.getInteger(context, (String)"slot") - 1;
        PickEngine.Outcome outcome = player == null ? t.engine().choose(slot) : t.engine().vote(player.getUUID(), slot);
        return WildcardsCommand.report((CommandSourceStack)context.getSource(), outcome);
    }

    private static int reroll(CommandContext<CommandSourceStack> context) {
        Triggers t = WildcardsCommand.triggers((CommandSourceStack)context.getSource());
        if (t == null) {
            return 0;
        }
        PickEngine.Outcome outcome = t.engine().reroll(IntegerArgumentType.getInteger(context, (String)"slot") - 1);
        if (outcome == PickEngine.Outcome.OK) {
            int left = t.engine().run().rerollPool();
            ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"wildcards.command.reroll.success", (Object[])new Object[]{left}), true);
            return 1;
        }
        return WildcardsCommand.report((CommandSourceStack)context.getSource(), outcome);
    }

    private static int report(CommandSourceStack source, PickEngine.Outcome outcome) {
        switch (outcome) {
            case OK: {
                return 1;
            }
            case NO_OPEN_PICK: {
                source.sendFailure((Component)Component.translatable((String)"wildcards.command.pick.none"));
                break;
            }
            case BAD_SLOT: {
                source.sendFailure((Component)Component.translatable((String)"wildcards.command.pick.bad_slot"));
                break;
            }
            case NO_REROLLS: {
                source.sendFailure((Component)Component.translatable((String)"wildcards.command.reroll.none"));
                break;
            }
            case GENERATION_FAILED: {
                source.sendFailure((Component)Component.translatable((String)"wildcards.command.reroll.failed"));
            }
        }
        return 0;
    }

    private static int rerollAdd(CommandContext<CommandSourceStack> context) {
        Triggers t = WildcardsCommand.triggers((CommandSourceStack)context.getSource());
        if (t == null) {
            return 0;
        }
        RunState run = t.engine().run();
        int n = IntegerArgumentType.getInteger(context, (String)"n");
        run.setRerollPool(run.rerollPool() + n);
        PickNetwork.syncAll();
        ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"wildcards.command.reroll.added", (Object[])new Object[]{n, run.rerollPool()}), true);
        return 1;
    }

    private static int trigger(CommandContext<CommandSourceStack> context, Rarity minimum) {
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        Triggers t = WildcardsCommand.triggers(source);
        if (t == null) {
            return 0;
        }
        if (minimum == null) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.give.bad_rarity", (Object[])new Object[]{"?", "?"}));
            return 0;
        }
        t.engine().enqueueForced("command", minimum);
        source.sendSuccess(() -> Component.translatable((String)"wildcards.command.trigger.success"), true);
        return 1;
    }

    private static int queue(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        Triggers t = WildcardsCommand.triggers(source);
        if (t == null) {
            return 0;
        }
        RunState run = t.engine().run();
        source.sendSuccess(() -> Component.translatable((String)"wildcards.command.queue.header", (Object[])new Object[]{run.queue().size(), run.openPick() == null ? Component.translatable((String)"wildcards.command.queue.no_open") : Component.literal((String)("#" + run.openPick().pickIndex() + " (" + run.openPick().source() + ")"))}), false);
        for (RunState.PendingPick p : run.queue()) {
            source.sendSuccess(() -> Component.literal((String)(" - " + p.source() + " (min " + p.minimum().name().toLowerCase(Locale.ROOT) + ")")), false);
        }
        source.sendSuccess(() -> Component.translatable((String)"wildcards.command.queue.status", (Object[])new Object[]{run.pickIndex(), run.rerollPool(), Math.round(run.progress() * 100.0), run.intervalTicksRemaining() < 0L ? "-" : String.valueOf(run.intervalTicksRemaining() / 20L)}), false);
        return run.queue().size();
    }

    private static int milestone(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        Triggers t = WildcardsCommand.triggers(source);
        if (t == null) {
            return 0;
        }
        String id = StringArgumentType.getString(context, (String)"id");
        if (t.engine().reachMilestone(id)) {
            source.sendSuccess(() -> Component.translatable((String)"wildcards.command.milestone.success", (Object[])new Object[]{id}), true);
            return 1;
        }
        source.sendFailure((Component)Component.translatable((String)"wildcards.command.milestone.already", (Object[])new Object[]{id}));
        return 0;
    }

    private static int progress(CommandContext<CommandSourceStack> context) {
        Triggers t = WildcardsCommand.triggers((CommandSourceStack)context.getSource());
        if (t == null) {
            return 0;
        }
        double p = DoubleArgumentType.getDouble(context, (String)"p");
        t.engine().run().setProgress(p);
        ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"wildcards.command.progress.set", (Object[])new Object[]{Math.round(p * 100.0)}), true);
        return 1;
    }

    private static int seed(CommandContext<CommandSourceStack> context, String value) {
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        Triggers t = WildcardsCommand.triggers(source);
        if (t == null) {
            return 0;
        }
        RunState run = t.engine().run();
        if (value == null) {
            long seed = run.seedOrDerive(t.server().overworld().getSeed());
            source.sendSuccess(() -> Component.translatable((String)"wildcards.command.seed.show", (Object[])new Object[]{seed}), false);
            return 1;
        }
        if (run.pickIndex() > 0 || !run.applied().isEmpty()) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.seed.locked"));
            return 0;
        }
        long seed = PendingSeed.parse(value);
        run.setSeed(seed);
        source.sendSuccess(() -> Component.translatable((String)"wildcards.command.seed.set", (Object[])new Object[]{seed}), true);
        return 1;
    }

    private static int interval(CommandContext<CommandSourceStack> context) {
        double max;
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        double min = DoubleArgumentType.getDouble(context, (String)"min");
        if (min > (max = DoubleArgumentType.getDouble(context, (String)"max"))) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.interval.bad"));
            return 0;
        }
        String error = WildcardsData.update(c -> c.withInterval((int)Math.round(min * 60.0), (int)Math.round(max * 60.0)));
        source.sendSuccess(() -> Component.translatable((String)"wildcards.command.interval.set", (Object[])new Object[]{min, max}), true);
        if (error != null) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.config.save_failed", (Object[])new Object[]{error}));
        }
        return 1;
    }

    private static int voteTime(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        int seconds = IntegerArgumentType.getInteger(context, (String)"seconds");
        String error = WildcardsData.update(c -> c.withVoteSeconds(seconds));
        source.sendSuccess(() -> Component.translatable((String)"wildcards.command.vote.set", (Object[])new Object[]{seconds}), true);
        if (error != null) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.config.save_failed", (Object[])new Object[]{error}));
        }
        return 1;
    }

    private static int actionCooldown(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        int seconds = IntegerArgumentType.getInteger(context, (String)"seconds");
        String error = WildcardsData.update(c -> c.withActionCooldown(seconds));
        source.sendSuccess(() -> Component.translatable((String)"wildcards.command.cooldown.set", (Object[])new Object[]{seconds}), true);
        if (error != null) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.config.save_failed", (Object[])new Object[]{error}));
        }
        return 1;
    }

    private static int setEnabled(CommandContext<CommandSourceStack> context, boolean enable) {
        boolean known;
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        String target = StringArgumentType.getString(context, (String)"target").trim().toLowerCase(Locale.ROOT);
        Category category = null;
        for (Category c : Category.values()) {
            if (!c.name().toLowerCase(Locale.ROOT).equals(target)) continue;
            category = c;
        }
        Object id = target.indexOf(58) < 0 ? "wildcards:" + target : target;
        ContentRegistry content = WildcardsData.content();
        boolean bl = known = category != null || content.modifier((String)id).isPresent() || content.combo((String)id).isPresent();
        if (!known) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.enable.unknown", (Object[])new Object[]{target}));
            return 0;
        }
        Category chosenCategory = category;
        String error = WildcardsData.update(arg_0 -> WildcardsCommand.lambda$setEnabled$0(chosenCategory, enable, (String)id, arg_0));
        source.sendSuccess(() -> Component.translatable((String)(enable ? "wildcards.command.enable.success" : "wildcards.command.disable.success"), (Object[])new Object[]{target}), true);
        if (error != null) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.config.save_failed", (Object[])new Object[]{error}));
        }
        return 1;
    }

    private static int configReload(CommandContext<CommandSourceStack> context) {
        DataProblems problems = WildcardsData.reloadConfig();
        ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.translatable((String)"wildcards.command.config.reloaded", (Object[])new Object[]{problems.errors().size()}), true);
        return 1;
    }

    private static int give(CommandContext<CommandSourceStack> context, String rarityText) {
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.not_running"));
            return 0;
        }
        Identifier parsed = IdentifierArgument.getId(context, (String)"id");
        String id = parsed.toString();
        RunState run = manager.run();
        ContentRegistry content = WildcardsData.content();
        ModifierDefinition modifier = content.modifier(id).orElse(null);
        if (modifier != null) {
            Rarity chosen;
            Rarity rarity = modifier.tiers().get(0).rarity();
            if (rarityText != null) {
                rarity = WildcardsCommand.parseRarity(rarityText);
            }
            if ((chosen = rarity) == null || modifier.tiers().stream().noneMatch(t -> t.rarity() == chosen)) {
                source.sendFailure((Component)Component.translatable((String)"wildcards.command.give.bad_rarity", (Object[])new Object[]{Component.translatable((String)LangKeys.modifierName(id)), rarityText}));
                return 0;
            }
            if (modifier.stacking() == Stacking.UNIQUE && run.takenIds().contains(id)) {
                source.sendFailure((Component)Component.translatable((String)"wildcards.command.give.already", (Object[])new Object[]{Component.translatable((String)LangKeys.modifierName(id))}));
                return 0;
            }
            boolean buff = modifier.polarity() == Polarity.BUFF;
            run.applyCard(new RunState.AppliedCard(chosen, null, buff ? id : null, buff ? null : id, -1));
            manager.rebuild();
            source.sendSuccess(() -> Component.translatable((String)"wildcards.command.give.success", (Object[])new Object[]{Component.translatable((String)LangKeys.modifierName(id))}), true);
            return 1;
        }
        LegendaryCombo combo = content.combo(id).orElse(null);
        if (combo != null) {
            if (run.takenIds().contains(id)) {
                source.sendFailure((Component)Component.translatable((String)"wildcards.command.give.already", (Object[])new Object[]{Component.translatable((String)combo.nameKey())}));
                return 0;
            }
            run.applyCard(new RunState.AppliedCard(Rarity.LEGENDARY, id, null, null, -1));
            manager.rebuild();
            source.sendSuccess(() -> Component.translatable((String)"wildcards.command.give.success", (Object[])new Object[]{Component.translatable((String)combo.nameKey())}), true);
            return 1;
        }
        source.sendFailure((Component)Component.translatable((String)"wildcards.command.give.unknown", (Object[])new Object[]{id}));
        return 0;
    }

    private static int listActive(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.not_running"));
            return 0;
        }
        Map<String, Integer> active = manager.activeStacks();
        if (active.isEmpty()) {
            source.sendSuccess(() -> Component.translatable((String)"wildcards.command.list.empty"), false);
            return 0;
        }
        ContentRegistry content = WildcardsData.content();
        source.sendSuccess(() -> Component.translatable((String)"wildcards.command.list.header", (Object[])new Object[]{active.size()}), false);
        for (Map.Entry<String, Integer> entry : active.entrySet()) {
            String key = entry.getKey();
            String id = key.replaceAll("(/buff|/debuff)$", "");
            LegendaryCombo combo = content.combo(id).orElse(null);
            MutableComponent name = combo != null ? Component.translatable((String)combo.nameKey()).append((Component)Component.literal((String)(key.endsWith("/buff") ? " (+)" : " (-)"))) : Component.translatable((String)LangKeys.modifierName(key));
            int stacks = entry.getValue();
            source.sendSuccess(() -> WildcardsCommand.lambda$listActive$2((Component)name, stacks), false);
        }
        int failed = manager.failedCount();
        if (failed > 0) {
            source.sendSuccess(() -> Component.translatable((String)"wildcards.command.list.failed", (Object[])new Object[]{failed}), false);
        }
        return active.size();
    }

    private static int listPool(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        Triggers t = WildcardsCommand.triggers(source);
        if (t == null) {
            return 0;
        }
        CardPool pool = t.pool();
        source.sendSuccess(() -> Component.translatable((String)"wildcards.command.list.pool.header"), false);
        int total = 0;
        for (Rarity r : List.of(Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC)) {
            int buffs = pool.buffs(r).size();
            int debuffs = pool.debuffs(r).size();
            total += buffs + debuffs;
            source.sendSuccess(() -> Component.translatable((String)"wildcards.command.list.pool.line", (Object[])new Object[]{Component.translatable((String)("wildcards.rarity." + r.name().toLowerCase(Locale.ROOT))), buffs, debuffs}), false);
        }
        int combos = pool.availableLegendaries().size();
        source.sendSuccess(() -> Component.translatable((String)"wildcards.command.list.pool.combos", (Object[])new Object[]{combos}), false);
        return total;
    }

    private static int timerBar(CommandContext<CommandSourceStack> context, Boolean on) {
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        Triggers triggers = Triggers.current();
        if (triggers == null) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.not_running"));
            return 0;
        }
        boolean now = on != null ? on : !triggers.timerBarOn();
        triggers.setTimerBar(now);
        source.sendSuccess(() -> Component.translatable((String)(now ? "wildcards.command.bar.on" : "wildcards.command.bar.off")), true);
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = (CommandSourceStack)context.getSource();
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            source.sendFailure((Component)Component.translatable((String)"wildcards.command.not_running"));
            return 0;
        }
        manager.run().reset();
        manager.rebuild();
        WorldCurse.refresh(source.getServer());
        PickNetwork.closeAll();
        PickNetwork.syncAll();
        source.sendSuccess(() -> Component.translatable((String)"wildcards.command.reset.success"), true);
        return 1;
    }

    private static /* synthetic */ Component lambda$listActive$2(Component name, int stacks) {
        return Component.literal((String)" - ").append(name).append((Component)Component.literal((String)(stacks > 1 ? " x" + stacks : "")));
    }

    private static /* synthetic */ WildcardsConfig lambda$setEnabled$0(Category chosenCategory, boolean enable, String id, WildcardsConfig c) {
        LinkedHashSet<String> ids = new LinkedHashSet<String>(c.disabledModifiers());
        LinkedHashSet<Category> cats = new LinkedHashSet<Category>(c.disabledCategories());
        if (chosenCategory != null) {
            if (enable) {
                cats.remove((Object)chosenCategory);
            } else {
                cats.add(chosenCategory);
            }
        } else if (enable) {
            ids.remove(id);
        } else {
            ids.add(id);
        }
        return c.withDisabled(ids, cats);
    }
}

