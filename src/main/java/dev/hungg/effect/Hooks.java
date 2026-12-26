/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.core.BlockPos
 *  net.minecraft.core.Direction
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.InteractionHand
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.animal.chicken.Chicken
 *  net.minecraft.world.entity.boss.enderdragon.EndCrystal
 *  net.minecraft.world.entity.projectile.arrow.AbstractArrow
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.level.block.state.BlockState
 *  net.minecraft.world.level.storage.loot.LootContext
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect;

import dev.hungg.config.SystemAdjust;
import dev.hungg.effect.EffectContext;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.phys.Vec3;

public final class Hooks {
    private Hooks() {
    }

    public static interface Sleep {
        default public void onStartSleeping(EffectContext ctx, ServerPlayer player) {
        }

        default public void onStopSleeping(EffectContext ctx, ServerPlayer player) {
        }
    }

    public static interface CrystalHit {
        public boolean soaksHit(EffectContext var1, EndCrystal var2, ServerLevel var3, DamageSource var4);
    }

    public static interface ArrowHit {
        public void onArrowHit(EffectContext var1, AbstractArrow var2, Entity var3, Vec3 var4, float var5);
    }

    public static interface WaterBottle {
        public void onWaterBottle(EffectContext var1, ServerPlayer var2);
    }

    public static interface DeathSave {
        public boolean savesFromDeath(EffectContext var1, LivingEntity var2, DamageSource var3);
    }

    public static interface ChickenTick {
        public void onChickenTick(EffectContext var1, Chicken var2);
    }

    public static interface ClientAction {
        public void onClientAction(EffectContext var1, ServerPlayer var2, String var3);
    }

    public static interface FoodEaten {
        public void onFoodEaten(EffectContext var1, ServerPlayer var2, ItemStack var3);
    }

    public static interface Click {
        public void onClick(EffectContext var1, ServerPlayer var2);
    }

    public static interface UseEntity {
        public boolean useOnEntity(EffectContext var1, ServerPlayer var2, InteractionHand var3, Entity var4);
    }

    public static interface EatScale {
        public double eatScale(EffectContext var1, ServerPlayer var2, ItemStack var3);
    }

    public static interface EmptyHandUse {
        public boolean emptyHandUse(EffectContext var1, ServerPlayer var2, InteractionHand var3);
    }

    public static interface BlockTouched {
        public void onBlockTouched(EffectContext var1, ServerPlayer var2, ServerLevel var3, BlockPos var4, Direction var5);
    }

    public static interface BlockBroken {
        public void onBlockBroken(EffectContext var1, ServerPlayer var2, ServerLevel var3, BlockPos var4, BlockState var5);
    }

    public static interface ItemUsed {
        public void onItemUsed(EffectContext var1, ServerPlayer var2, InteractionHand var3);
    }

    public static interface HitFilter {
        public boolean ignoresHit(EffectContext var1, LivingEntity var2, DamageSource var3);
    }

    public static interface Death {
        public void onDeath(EffectContext var1, LivingEntity var2, DamageSource var3);
    }

    public static interface SpearChargeBlock {
        public boolean blocksSpearCharge(LivingEntity var1);
    }

    public static interface ReleaseUse {
        public void onReleaseUse(EffectContext var1, ServerPlayer var2, ItemStack var3, int var4);
    }

    public static interface ProjectileSpread {
        public double spreadDelta();
    }

    public static interface SilkTouch {
    }

    public static interface BlockBreak {
        public boolean allowBreak(EffectContext var1, ServerPlayer var2, ServerLevel var3, BlockPos var4, BlockState var5);
    }

    public static interface AttributeOwner {
        public Identifier modifierId();
    }

    public static interface Flag {
        public String flag();
    }

    public static interface System {
        public SystemAdjust adjust();
    }

    public static interface KeepInventory {
    }

    public static interface Food {
        public double foodDelta();
    }

    public static interface EntityLoad {
        public void onEntityLoad(EffectContext var1, Entity var2);
    }

    public static interface Combat {
        default public void onKill(EffectContext ctx, ServerPlayer killer, LivingEntity victim) {
        }

        default public void onDamageDealt(EffectContext ctx, ServerPlayer attacker, LivingEntity victim, DamageSource source, float amount) {
        }

        default public void onPlayerHurt(EffectContext ctx, ServerPlayer victim, float amount) {
        }
    }

    public static interface PlayerAttack {
        public void onAttack(EffectContext var1, ServerPlayer var2, Entity var3);
    }

    public static interface UseItem {
        public boolean allowUse(EffectContext var1, ServerPlayer var2, ItemStack var3);
    }

    public static interface Loot {
        public void modifyDrops(EffectContext var1, LootContext var2, List<ItemStack> var3);
    }

    public static interface Durability {
        public double durabilityDelta();
    }

    public static interface FreeArrow {
        public double freeArrowChance();
    }

    public static interface FurnaceSpeed {
        public double furnaceSpeedDelta();
    }

    public static interface Hunger {
        public double exhaustionDelta();
    }

    public static interface Damage {
        public float modifyDamage(EffectContext var1, LivingEntity var2, DamageSource var3, float var4);
    }

    public static interface Ticking {
        public void tick(EffectContext var1);
    }
}

