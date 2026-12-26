/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.Holder
 *  net.minecraft.core.Registry
 *  net.minecraft.core.registries.Registries
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.tags.ItemTags
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.animal.chicken.Chicken
 *  net.minecraft.world.entity.boss.enderdragon.EndCrystal
 *  net.minecraft.world.entity.monster.cubemob.AbstractCubeMob
 *  net.minecraft.world.entity.projectile.arrow.AbstractArrow
 *  net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemInstance
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.item.MaceItem
 *  net.minecraft.world.item.enchantment.Enchantments
 *  net.minecraft.world.level.ItemLike
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect;

import dev.hungg.effect.EffectManager;
import dev.hungg.effect.WorldCurse;
import dev.hungg.effect.types.EmeraldSplashEffect;
import dev.hungg.effect.types.IllagerTruceEffect;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.monster.cubemob.AbstractCubeMob;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.phys.Vec3;

public final class EffectHooks {
    public static volatile BooleanSupplier clientSandEdible = () -> false;
    public static volatile BooleanSupplier clientParry = () -> false;
    public static volatile BooleanSupplier clientInfiniteStock = () -> false;
    public static volatile BooleanSupplier clientGlider = () -> false;
    public static volatile Predicate<LivingEntity> clientSpearChargeBlock;

    private EffectHooks() {
    }

    public static float modifyDamage(LivingEntity victim, DamageSource source, float amount) {
        float cursed = amount;
        try {
            cursed = WorldCurse.modifyDamage(victim, source, amount);
        }
        catch (Throwable t) {
            cursed = amount;
        }
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return cursed;
        }
        try {
            return manager.modifyDamage(victim, source, cursed);
        }
        catch (Throwable t) {
            return cursed;
        }
    }

    public static boolean ignoresHit(LivingEntity victim, DamageSource source) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return false;
        }
        try {
            return manager.ignoresHit(victim, source);
        }
        catch (Throwable t) {
            return false;
        }
    }

    public static boolean sandEdible() {
        EffectManager manager = EffectManager.current();
        if (manager != null) {
            return manager.hasFlag("pharaohs_curse");
        }
        return clientSandEdible.getAsBoolean();
    }

    public static boolean instantFishing() {
        EffectManager manager = EffectManager.current();
        return manager != null && manager.hasFlag("how_to_fish");
    }

    public static boolean parryActive() {
        EffectManager manager = EffectManager.current();
        if (manager != null) {
            return manager.hasFlag("parry");
        }
        return clientParry.getAsBoolean();
    }

    public static boolean infiniteStock() {
        EffectManager manager = EffectManager.current();
        if (manager != null) {
            return manager.hasFlag("infinite_stock");
        }
        return clientInfiniteStock.getAsBoolean();
    }

    public static boolean sleepAnytime() {
        EffectManager manager = EffectManager.current();
        return manager != null && manager.hasFlag("youtubers_sleep_schedule");
    }

    public static boolean gliderActive() {
        EffectManager manager = EffectManager.current();
        if (manager != null) {
            return manager.hasFlag("glider");
        }
        return clientGlider.getAsBoolean();
    }

    public static void ateFood(ServerPlayer player, ItemStack food) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return;
        }
        try {
            manager.onFoodEaten(player, food);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public static void clientAction(ServerPlayer player, String action) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return;
        }
        try {
            manager.onClientAction(player, action);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public static void clicked(ServerPlayer player) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return;
        }
        try {
            manager.onClick(player);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public static void chickenTick(Chicken chicken) {
        if (chicken.tickCount % 20 != 0 || !chicken.entityTags().contains("wildcards_diamond_chicken")) {
            return;
        }
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return;
        }
        try {
            manager.chickenTick(chicken);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public static boolean emptyHandUse(ServerPlayer player, InteractionHand hand) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return false;
        }
        try {
            return manager.emptyHandUse(player, hand);
        }
        catch (Throwable t) {
            return false;
        }
    }

    public static void eatStart(ServerPlayer player, ItemStack food) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return;
        }
        try {
            manager.beginEat(player, food);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public static void eatEnd() {
        EffectManager manager = EffectManager.current();
        if (manager != null) {
            manager.endEat();
        }
    }

    public static boolean smashes(Item item, LivingEntity attacker) {
        if (item instanceof MaceItem || !(attacker instanceof ServerPlayer)) {
            return false;
        }
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return false;
        }
        try {
            return manager.hasFlag("smash_bros");
        }
        catch (Throwable t) {
            return false;
        }
    }

    public static float smashBonus(Entity victim, float damage, DamageSource source) {
        return Items.MACE.getAttackDamageBonus(victim, damage, source) * (damage / 6.0f);
    }

    public static boolean emeraldHit(Snowball ball, Entity target) {
        try {
            return EmeraldSplashEffect.hit(ball, target);
        }
        catch (Throwable t) {
            return false;
        }
    }

    public static boolean savesFromDeath(LivingEntity victim, DamageSource source) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return false;
        }
        try {
            return manager.savesFromDeath(victim, source);
        }
        catch (Throwable t) {
            return false;
        }
    }

    public static void arrowHit(AbstractArrow arrow, Entity target, Vec3 at, float damage) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return;
        }
        try {
            manager.onArrowHit(arrow, target, at, damage);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public static boolean soaksCrystalHit(EndCrystal crystal, ServerLevel level, DamageSource source) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return false;
        }
        try {
            return manager.soaksCrystalHit(crystal, level, source);
        }
        catch (Throwable t) {
            return false;
        }
    }

    public static void releaseUse(ServerPlayer player, ItemStack stack, int ticksHeld) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return;
        }
        try {
            manager.onReleaseUse(player, stack, ticksHeld);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public static boolean blocksSpearCharge(LivingEntity user) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            Predicate<LivingEntity> client = clientSpearChargeBlock;
            return client != null && client.test(user);
        }
        try {
            return manager.blocksSpearCharge(user);
        }
        catch (Throwable t) {
            return false;
        }
    }

    public static void waterBottle(ServerPlayer player) {
        EffectManager manager = EffectManager.current();
        if (manager != null) {
            manager.onWaterBottle(player);
        }
    }

    public static float modifyExhaustion(float amount) {
        EffectManager manager = EffectManager.current();
        if (manager == null || amount <= 0.0f) {
            return amount;
        }
        return (float)((double)amount * manager.exhaustionMultiplier());
    }

    public static int modifyFood(int food) {
        EffectManager manager = EffectManager.current();
        if (manager == null || food <= 0) {
            return food;
        }
        return Math.max(1, (int)Math.round((double)food * manager.foodMultiplier()));
    }

    public static float modifySaturation(float saturation) {
        EffectManager manager = EffectManager.current();
        if (manager == null || saturation <= 0.0f) {
            return saturation;
        }
        return (float)((double)saturation * manager.foodMultiplier());
    }

    public static boolean keepInventory() {
        EffectManager manager = EffectManager.current();
        return manager != null && manager.keepInventory();
    }

    public static int elderCurseInterval(int original) {
        EffectManager manager = EffectManager.current();
        return manager != null && manager.hasFlag("relentless_guardian") ? 100 : original;
    }

    public static int elderCurseRefresh(int original) {
        EffectManager manager = EffectManager.current();
        return manager != null && manager.hasFlag("relentless_guardian") ? 6001 : original;
    }

    public static int furnaceCookTime(int ticks) {
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return ticks;
        }
        try {
            double speed = manager.furnaceSpeed();
            return speed == 1.0 ? ticks : (int)Math.ceil((double)ticks / speed);
        }
        catch (Throwable t) {
            return ticks;
        }
    }

    public static boolean freeArrow(LivingEntity shooter, ItemStack projectile) {
        EffectManager manager = EffectManager.current();
        if (manager == null || !(shooter instanceof ServerPlayer) || !projectile.is(ItemTags.ARROWS)) {
            return false;
        }
        try {
            return ThreadLocalRandom.current().nextDouble() < manager.freeArrowChance();
        }
        catch (Throwable t) {
            return false;
        }
    }

    public static int modifyDurability(int amount) {
        EffectManager manager = EffectManager.current();
        if (manager == null || amount <= 0) {
            return amount;
        }
        double scaled = (double)amount * manager.durabilityMultiplier();
        int whole = (int)Math.floor(scaled);
        if (ThreadLocalRandom.current().nextDouble() < scaled - (double)whole) {
            ++whole;
        }
        return Math.max(0, whole);
    }

    public static ItemInstance withSilkTouch(ItemInstance tool, ServerLevel level, Entity breaker) {
        EffectManager manager = EffectManager.current();
        if (manager == null || !manager.silkTouch() || !(breaker instanceof ServerPlayer)) {
            return tool;
        }
        try {
            if (!(tool instanceof ItemStack)) {
                return tool;
            }
            ItemStack stack = (ItemStack)tool;
            ItemStack copy = stack.isEmpty() ? new ItemStack((ItemLike)Items.STICK) : stack.copy();
            Registry enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
            copy.enchant((Holder)enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
            return copy;
        }
        catch (Throwable t) {
            return tool;
        }
    }

    public static float modifySpread(Entity owner, float uncertainty) {
        EffectManager manager = EffectManager.current();
        if (manager == null || uncertainty <= 0.0f || !(owner instanceof ServerPlayer)) {
            return uncertainty;
        }
        return (float)((double)uncertainty * manager.projectileSpread());
    }

    public static LivingEntity filterTarget(Mob mob, LivingEntity target) {
        if (!(target instanceof ServerPlayer)) {
            return target;
        }
        EffectManager manager = EffectManager.current();
        if (manager == null) {
            return target;
        }
        try {
            if (mob instanceof AbstractCubeMob && manager.hasFlag("slime_truce")) {
                return null;
            }
            if (!manager.hasFlag("illager_truce")) {
                return target;
            }
            if (!IllagerTruceEffect.isIllager(mob.getType())) {
                return target;
            }
            return IllagerTruceEffect.provoked(mob, target) ? target : null;
        }
        catch (Throwable t) {
            return target;
        }
    }
}

