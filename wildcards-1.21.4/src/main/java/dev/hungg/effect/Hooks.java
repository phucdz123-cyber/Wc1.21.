package dev.hungg.effect;

import dev.hungg.config.SystemAdjust;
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

   public interface ArrowHit {
      void onArrowHit(EffectContext var1, AbstractArrow var2, Entity var3, Vec3 var4, float var5);
   }

   public interface AttributeOwner {
      Identifier modifierId();
   }

   public interface BlockBreak {
      boolean allowBreak(EffectContext var1, ServerPlayer var2, ServerLevel var3, BlockPos var4, BlockState var5);
   }

   public interface BlockBroken {
      void onBlockBroken(EffectContext var1, ServerPlayer var2, ServerLevel var3, BlockPos var4, BlockState var5);
   }

   public interface BlockTouched {
      void onBlockTouched(EffectContext var1, ServerPlayer var2, ServerLevel var3, BlockPos var4, Direction var5);
   }

   public interface ChickenTick {
      void onChickenTick(EffectContext var1, Chicken var2);
   }

   public interface Click {
      void onClick(EffectContext var1, ServerPlayer var2);
   }

   public interface ClientAction {
      void onClientAction(EffectContext var1, ServerPlayer var2, String var3);
   }

   public interface Combat {
      default void onKill(EffectContext ctx, ServerPlayer killer, LivingEntity victim) {
      }

      default void onDamageDealt(EffectContext ctx, ServerPlayer attacker, LivingEntity victim, DamageSource source, float amount) {
      }

      default void onPlayerHurt(EffectContext ctx, ServerPlayer victim, float amount) {
      }
   }

   public interface CrystalHit {
      boolean soaksHit(EffectContext var1, EndCrystal var2, ServerLevel var3, DamageSource var4);
   }

   public interface Damage {
      float modifyDamage(EffectContext var1, LivingEntity var2, DamageSource var3, float var4);
   }

   public interface Death {
      void onDeath(EffectContext var1, LivingEntity var2, DamageSource var3);
   }

   public interface DeathSave {
      boolean savesFromDeath(EffectContext var1, LivingEntity var2, DamageSource var3);
   }

   public interface Durability {
      double durabilityDelta();
   }

   public interface EatScale {
      double eatScale(EffectContext var1, ServerPlayer var2, ItemStack var3);
   }

   public interface EmptyHandUse {
      boolean emptyHandUse(EffectContext var1, ServerPlayer var2, InteractionHand var3);
   }

   public interface EntityLoad {
      void onEntityLoad(EffectContext var1, Entity var2);
   }

   public interface Flag {
      String flag();
   }

   public interface Food {
      double foodDelta();
   }

   public interface FoodEaten {
      void onFoodEaten(EffectContext var1, ServerPlayer var2, ItemStack var3);
   }

   public interface FreeArrow {
      double freeArrowChance();
   }

   public interface FurnaceSpeed {
      double furnaceSpeedDelta();
   }

   public interface HitFilter {
      boolean ignoresHit(EffectContext var1, LivingEntity var2, DamageSource var3);
   }

   public interface Hunger {
      double exhaustionDelta();
   }

   public interface ItemUsed {
      void onItemUsed(EffectContext var1, ServerPlayer var2, InteractionHand var3);
   }

   public interface KeepInventory {
   }

   public interface Loot {
      void modifyDrops(EffectContext var1, LootContext var2, List<ItemStack> var3);
   }

   public interface PlayerAttack {
      void onAttack(EffectContext var1, ServerPlayer var2, Entity var3);
   }

   public interface ProjectileSpread {
      double spreadDelta();
   }

   public interface ReleaseUse {
      void onReleaseUse(EffectContext var1, ServerPlayer var2, ItemStack var3, int var4);
   }

   public interface SilkTouch {
   }

   public interface Sleep {
      default void onStartSleeping(EffectContext ctx, ServerPlayer player) {
      }

      default void onStopSleeping(EffectContext ctx, ServerPlayer player) {
      }
   }

   public interface SpearChargeBlock {
      boolean blocksSpearCharge(LivingEntity var1);
   }

   public interface System {
      SystemAdjust adjust();
   }

   public interface Ticking {
      void tick(EffectContext var1);
   }

   public interface UseEntity {
      boolean useOnEntity(EffectContext var1, ServerPlayer var2, InteractionHand var3, Entity var4);
   }

   public interface UseItem {
      boolean allowUse(EffectContext var1, ServerPlayer var2, ItemStack var3);
   }

   public interface WaterBottle {
      void onWaterBottle(EffectContext var1, ServerPlayer var2);
   }
}
