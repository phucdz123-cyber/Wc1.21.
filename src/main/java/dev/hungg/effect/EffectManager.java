/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Direction
 *  net.minecraft.core.Holder
 *  net.minecraft.core.registries.BuiltInRegistries
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.MinecraftServer
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.ai.attributes.AttributeInstance
 *  net.minecraft.world.entity.ai.attributes.AttributeModifier
 *  net.minecraft.world.entity.animal.chicken.Chicken
 *  net.minecraft.world.entity.boss.enderdragon.EndCrystal
 *  net.minecraft.world.entity.projectile.arrow.AbstractArrow
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.storage.loot.LootContext
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect;

import dev.hungg.Wildcards;
import dev.hungg.achievement.Achievements;
import dev.hungg.config.SystemAdjust;
import dev.hungg.data.WildcardsData;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.EffectResolver;
import dev.hungg.effect.EffectTypes;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.Resolved;
import dev.hungg.network.PickNetwork;
import dev.hungg.state.RunState;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.phys.Vec3;

public final class EffectManager {
    private static volatile EffectManager current;
    private final MinecraftServer server;
    private final RunState run;
    private final EffectContext ctx;
    private final Map<String, Active> active = new LinkedHashMap<String, Active>();
    private final Set<Effect> failed = ConcurrentHashMap.newKeySet();
    private final Set<String> warned = new HashSet<String>();
    private volatile Snapshot snapshot = Snapshot.EMPTY;
    private double eatScale = 1.0;

    private EffectManager(MinecraftServer server, RunState run) {
        this.server = server;
        this.run = run;
        this.ctx = new EffectContext(server, run, this::hasFlag, this::rebuild);
    }

    public static EffectManager current() {
        return current;
    }

    static void start(MinecraftServer server, RunState run) {
        EffectManager manager;
        current = manager = new EffectManager(server, run);
        manager.rebuild();
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            manager.onPlayerReady(player);
        }
    }

    static void stop() {
        current = null;
    }

    public RunState run() {
        return this.run;
    }

    MinecraftServer server() {
        return this.server;
    }

    public void rebuild() {
        Map<String, Resolved> wanted = EffectResolver.resolve(this.run, WildcardsData.content(), message -> {
            if (this.warned.add((String)message)) {
                Wildcards.LOGGER.warn(message);
            }
        });
        Iterator<Active> it = this.active.values().iterator();
        while (it.hasNext()) {
            Active old = it.next();
            Resolved w = wanted.get(old.resolved().key());
            if (w != null && w.equals(old.resolved())) continue;
            for (Effect part : old.parts()) {
                this.guard(part, "remove", () -> part.remove(this.ctx));
            }
            it.remove();
        }
        for (Resolved w : wanted.values()) {
            if (this.active.containsKey(w.key())) continue;
            try {
                Effect effect = EffectTypes.create(w);
                Active created = new Active(w, effect.parts());
                this.active.put(w.key(), created);
                for (Effect part : created.parts()) {
                    this.guard(part, "apply", () -> part.apply(this.ctx));
                }
            }
            catch (RuntimeException e) {
                if (!this.warned.add("create:" + w.key() + ":" + String.valueOf(w.applications()))) continue;
                Wildcards.LOGGER.error("Could not start effect '{}' ({}): {}", new Object[]{w.key(), w.type(), e.getMessage()});
            }
        }
        this.publish();
        PickNetwork.syncAll();
        Achievements.onCardsChanged(this.server, this.run);
    }

    private void publish() {
        ArrayList<Effect> all = new ArrayList<Effect>();
        for (Active a : this.active.values()) {
            all.addAll(a.parts());
        }
        this.snapshot = new Snapshot(all);
        this.failed.retainAll(all);
    }

    public Map<String, Integer> activeStacks() {
        LinkedHashMap<String, Integer> out = new LinkedHashMap<String, Integer>();
        for (Active a : this.active.values()) {
            out.put(a.resolved().key(), a.resolved().stacks());
        }
        return out;
    }

    public int failedCount() {
        return this.failed.size();
    }

    public void onPlayerReady(ServerPlayer player) {
        this.sweep(player);
        for (Effect e : this.snapshot.all) {
            this.guard(e, "applyToPlayer", () -> e.applyToPlayer(this.ctx, player));
        }
    }

    private void sweep(ServerPlayer player) {
        try {
            Set<Identifier> owned = this.snapshot.totals.attributeModifiers();
            List holders = BuiltInRegistries.ATTRIBUTE.listElements().toList();
            for (Holder holder : holders) {
                AttributeInstance instance = player.getAttribute(holder);
                if (instance == null) continue;
                for (AttributeModifier modifier : List.copyOf(instance.getPermanentModifiers())) {
                    Identifier id = modifier.id();
                    if (!id.getNamespace().equals("wildcards") || !id.getPath().startsWith("effect/") || owned.contains(id)) continue;
                    instance.removeModifier(id);
                }
            }
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
        catch (RuntimeException e) {
            Wildcards.LOGGER.error("Could not clean up stale modifiers for {}", (Object)player.getName().getString(), (Object)e);
        }
    }

    public boolean hasFlag(String flag) {
        return this.snapshot.totals.flags().contains(flag);
    }

    public double exhaustionMultiplier() {
        return this.snapshot.totals.exhaustion();
    }

    public double durabilityMultiplier() {
        return this.snapshot.totals.durability();
    }

    public double furnaceSpeed() {
        return this.snapshot.totals.furnace();
    }

    public double freeArrowChance() {
        return this.snapshot.totals.freeArrow();
    }

    public double foodMultiplier() {
        return this.snapshot.totals.food() * this.eatScale;
    }

    public void beginEat(ServerPlayer player, ItemStack food) {
        double scale = 1.0;
        for (Hooks.EatScale e : this.snapshot.with(Hooks.EatScale.class)) {
            scale *= this.guard((Effect)((Object)e), "eatScale", 1.0, () -> e.eatScale(this.ctx, player, food)).doubleValue();
        }
        this.eatScale = scale;
    }

    public void endEat() {
        this.eatScale = 1.0;
    }

    public boolean emptyHandUse(ServerPlayer player, InteractionHand hand) {
        return this.anyYes(Hooks.EmptyHandUse.class, "emptyHandUse", u -> u.emptyHandUse(this.ctx, player, hand));
    }

    public void onFoodEaten(ServerPlayer player, ItemStack food) {
        this.each(Hooks.FoodEaten.class, "onFoodEaten", f -> f.onFoodEaten(this.ctx, player, food));
    }

    public void onClientAction(ServerPlayer player, String action) {
        this.each(Hooks.ClientAction.class, "onClientAction", a -> a.onClientAction(this.ctx, player, action));
    }

    public void onClick(ServerPlayer player) {
        this.each(Hooks.Click.class, "onClick", c -> c.onClick(this.ctx, player));
    }

    public boolean useOnEntity(ServerPlayer player, InteractionHand hand, Entity target) {
        return this.anyYes(Hooks.UseEntity.class, "useOnEntity", u -> u.useOnEntity(this.ctx, player, hand, target));
    }

    public void chickenTick(Chicken chicken) {
        this.each(Hooks.ChickenTick.class, "onChickenTick", t -> t.onChickenTick(this.ctx, chicken));
    }

    void onBlockTouched(ServerPlayer player, ServerLevel level, BlockPos pos, Direction face) {
        this.each(Hooks.BlockTouched.class, "onBlockTouched", b -> b.onBlockTouched(this.ctx, player, level, pos, face));
    }

    void onBlockBroken(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        this.each(Hooks.BlockBroken.class, "onBlockBroken", b -> b.onBlockBroken(this.ctx, player, level, pos, state));
    }

    public double projectileSpread() {
        return this.snapshot.totals.spread();
    }

    public boolean keepInventory() {
        return this.snapshot.totals.keepInventory();
    }

    public boolean silkTouch() {
        return this.snapshot.totals.silkTouch();
    }

    public SystemAdjust systemAdjust() {
        return this.snapshot.totals.system();
    }

    public float modifyDamage(LivingEntity victim, DamageSource source, float amount) {
        float result = amount;
        for (Hooks.Damage d : this.snapshot.with(Hooks.Damage.class)) {
            float before;
            result = this.guard((Effect)((Object)d), "modifyDamage", Float.valueOf(before = result), () -> Float.valueOf(d.modifyDamage(this.ctx, victim, source, before))).floatValue();
            if (!Float.isNaN(result) && !Float.isInfinite(result) && !(result < 0.0f)) continue;
            result = before;
        }
        return result;
    }

    public boolean ignoresHit(LivingEntity victim, DamageSource source) {
        return this.anyYes(Hooks.HitFilter.class, "ignoresHit", f -> f.ignoresHit(this.ctx, victim, source));
    }

    public boolean savesFromDeath(LivingEntity entity, DamageSource source) {
        return this.anyYes(Hooks.DeathSave.class, "savesFromDeath", d -> d.savesFromDeath(this.ctx, entity, source));
    }

    public void onWaterBottle(ServerPlayer player) {
        this.each(Hooks.WaterBottle.class, "onWaterBottle", w -> w.onWaterBottle(this.ctx, player));
    }

    public void onArrowHit(AbstractArrow arrow, Entity target, Vec3 at, float damage) {
        this.each(Hooks.ArrowHit.class, "onArrowHit", a -> a.onArrowHit(this.ctx, arrow, target, at, damage));
    }

    public boolean soaksCrystalHit(EndCrystal crystal, ServerLevel level, DamageSource source) {
        return this.anyYes(Hooks.CrystalHit.class, "soaksHit", c -> c.soaksHit(this.ctx, crystal, level, source));
    }

    void tick() {
        this.each(Hooks.Ticking.class, "tick", t -> t.tick(this.ctx));
    }

    void modifyDrops(LootContext context, List<ItemStack> drops) {
        this.each(Hooks.Loot.class, "modifyDrops", l -> l.modifyDrops(this.ctx, context, drops));
    }

    void onItemUsed(ServerPlayer player, InteractionHand hand) {
        this.each(Hooks.ItemUsed.class, "onItemUsed", u -> u.onItemUsed(this.ctx, player, hand));
    }

    boolean allowUse(ServerPlayer player, ItemStack stack) {
        return this.allAllow(Hooks.UseItem.class, "allowUse", u -> u.allowUse(this.ctx, player, stack));
    }

    boolean allowBreak(ServerPlayer player, ServerLevel level, BlockPos pos, BlockState state) {
        return this.allAllow(Hooks.BlockBreak.class, "allowBreak", b -> b.allowBreak(this.ctx, player, level, pos, state));
    }

    void onSleep(ServerPlayer player, boolean start) {
        this.each(Hooks.Sleep.class, start ? "onStartSleeping" : "onStopSleeping", s -> {
            if (start) {
                s.onStartSleeping(this.ctx, player);
            } else {
                s.onStopSleeping(this.ctx, player);
            }
        });
    }

    void onAttack(ServerPlayer player, Entity target) {
        this.each(Hooks.PlayerAttack.class, "onAttack", a -> a.onAttack(this.ctx, player, target));
    }

    void onDamageDealt(ServerPlayer attacker, LivingEntity victim, DamageSource source, float amount) {
        this.each(Hooks.Combat.class, "onDamageDealt", c -> c.onDamageDealt(this.ctx, attacker, victim, source, amount));
    }

    public void onReleaseUse(ServerPlayer player, ItemStack stack, int ticksHeld) {
        this.each(Hooks.ReleaseUse.class, "onReleaseUse", r -> r.onReleaseUse(this.ctx, player, stack, ticksHeld));
    }

    public boolean blocksSpearCharge(LivingEntity user) {
        return this.anyYes(Hooks.SpearChargeBlock.class, "blocksSpearCharge", s -> s.blocksSpearCharge(user));
    }

    void onDeath(LivingEntity entity, DamageSource source) {
        this.each(Hooks.Death.class, "onDeath", d -> d.onDeath(this.ctx, entity, source));
    }

    void onKill(ServerPlayer killer, LivingEntity victim) {
        this.each(Hooks.Combat.class, "onKill", c -> c.onKill(this.ctx, killer, victim));
    }

    void onPlayerHurt(ServerPlayer victim, float amount) {
        this.each(Hooks.Combat.class, "onPlayerHurt", c -> c.onPlayerHurt(this.ctx, victim, amount));
    }

    void onEntityLoad(Entity entity) {
        this.each(Hooks.EntityLoad.class, "onEntityLoad", l -> l.onEntityLoad(this.ctx, entity));
    }

    private <T> void each(Class<T> hook, String name, Consumer<T> call) {
        for (Object h : this.snapshot.with(hook)) {
            this.guard((Effect)h, name, () -> call.accept(h));
        }
    }

    private <T> boolean allAllow(Class<T> hook, String name, Predicate<T> check) {
        for (Object h : this.snapshot.with(hook)) {
            if (this.guard((Effect)h, name, true, () -> check.test(h)).booleanValue()) continue;
            return false;
        }
        return true;
    }

    private <T> boolean anyYes(Class<T> hook, String name, Predicate<T> check) {
        for (Object h : this.snapshot.with(hook)) {
            if (!this.guard((Effect)h, name, false, () -> check.test(h)).booleanValue()) continue;
            return true;
        }
        return false;
    }

    private void guard(Effect effect, String hook, Runnable action) {
        if (this.failed.contains(effect)) {
            return;
        }
        try {
            action.run();
        }
        catch (Throwable t) {
            this.fail(effect, hook, t);
        }
    }

    private <T> T guard(Effect effect, String hook, T fallback, Supplier<T> action) {
        if (this.failed.contains(effect)) {
            return fallback;
        }
        try {
            return action.get();
        }
        catch (Throwable t) {
            this.fail(effect, hook, t);
            return fallback;
        }
    }

    private void fail(Effect effect, String hook, Throwable t) {
        if (this.failed.add(effect)) {
            Wildcards.LOGGER.error("Effect '{}' failed in {} and is disabled until the next reload", new Object[]{effect.key(), hook, t});
        }
    }

    private static final class Snapshot {
        static final Snapshot EMPTY = new Snapshot(List.of());
        final List<Effect> all;
        final Totals totals;
        private final Map<Class<?>, List<?>> byHook = new ConcurrentHashMap();

        Snapshot(List<Effect> all) {
            this.all = List.copyOf(all);
            this.totals = Totals.of(this.all);
        }

        <T> List<T> with(Class<T> hook) {
            return this.byHook.computeIfAbsent(hook, h -> {
                ArrayList out = new ArrayList();
                for (Effect e : this.all) {
                    if (!hook.isInstance(e)) continue;
                    out.add(hook.cast(e));
                }
                return List.copyOf(out);
            });
        }
    }

    private record Active(Resolved resolved, List<Effect> parts) {
    }

    private record Totals(double exhaustion, double durability, double food, double spread, double furnace, double freeArrow, boolean keepInventory, boolean silkTouch, Set<String> flags, Set<Identifier> attributeModifiers, SystemAdjust system) {
        static Totals of(List<Effect> all) {
            double exhaustion = 1.0;
            double durability = 1.0;
            double food = 1.0;
            double spread = 1.0;
            double furnace = 1.0;
            double freeArrow = 0.0;
            boolean keep = false;
            boolean silk = false;
            HashSet<String> flags = new HashSet<String>();
            HashSet<Identifier> modifiers = new HashSet<Identifier>();
            SystemAdjust system = SystemAdjust.NONE;
            for (Effect e : all) {
                if (e instanceof Hooks.Hunger) {
                    Hooks.Hunger h = (Hooks.Hunger)((Object)e);
                    exhaustion += h.exhaustionDelta();
                }
                if (e instanceof Hooks.Durability) {
                    Hooks.Durability d = (Hooks.Durability)((Object)e);
                    durability += d.durabilityDelta();
                }
                if (e instanceof Hooks.Food) {
                    Hooks.Food f = (Hooks.Food)((Object)e);
                    food += f.foodDelta();
                }
                if (e instanceof Hooks.ProjectileSpread) {
                    Hooks.ProjectileSpread p = (Hooks.ProjectileSpread)((Object)e);
                    spread += p.spreadDelta();
                }
                if (e instanceof Hooks.FurnaceSpeed) {
                    Hooks.FurnaceSpeed s = (Hooks.FurnaceSpeed)((Object)e);
                    furnace += s.furnaceSpeedDelta();
                }
                if (e instanceof Hooks.FreeArrow) {
                    Hooks.FreeArrow a = (Hooks.FreeArrow)((Object)e);
                    freeArrow += a.freeArrowChance();
                }
                if (e instanceof Hooks.KeepInventory) {
                    keep = true;
                }
                if (e instanceof Hooks.SilkTouch) {
                    silk = true;
                }
                if (e instanceof Hooks.Flag) {
                    Hooks.Flag flag = (Hooks.Flag)((Object)e);
                    flags.add(flag.flag());
                }
                if (e instanceof Hooks.System) {
                    Hooks.System sys = (Hooks.System)((Object)e);
                    system = system.plus(sys.adjust());
                }
                if (!(e instanceof Hooks.AttributeOwner)) continue;
                Hooks.AttributeOwner o = (Hooks.AttributeOwner)((Object)e);
                modifiers.add(o.modifierId());
            }
            return new Totals(Math.max(0.05, Math.min(10.0, exhaustion)), Math.max(0.05, Math.min(10.0, durability)), Math.max(0.1, Math.min(5.0, food)), Math.max(0.0, Math.min(20.0, spread)), Math.max(0.1, Math.min(5.0, furnace)), Math.max(0.0, Math.min(1.0, freeArrow)), keep, silk, Set.copyOf(flags), Set.copyOf(modifiers), system);
        }
    }
}

