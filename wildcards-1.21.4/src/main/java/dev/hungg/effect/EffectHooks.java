package dev.hungg.effect;

import dev.hungg.effect.types.EmeraldSplashEffect;
import dev.hungg.effect.types.IllagerTruceEffect;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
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
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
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
      float cursed;
      try {
         cursed = WorldCurse.modifyDamage(victim, source, amount);
      } catch (Throwable t) {
         cursed = amount;
      }

      EffectManager manager = EffectManager.current();
      if (manager == null) {
         return cursed;
      }

      try {
         return manager.modifyDamage(victim, source, cursed);
      } catch (Throwable t) {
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
      } catch (Throwable t) {
         return false;
      }
   }

   public static boolean sandEdible() {
      EffectManager manager = EffectManager.current();
      return manager != null ? manager.hasFlag("pharaohs_curse") : clientSandEdible.getAsBoolean();
   }

   public static boolean instantFishing() {
      EffectManager manager = EffectManager.current();
      return manager != null && manager.hasFlag("how_to_fish");
   }

   public static boolean parryActive() {
      EffectManager manager = EffectManager.current();
      return manager != null ? manager.hasFlag("parry") : clientParry.getAsBoolean();
   }

   public static boolean infiniteStock() {
      EffectManager manager = EffectManager.current();
      return manager != null ? manager.hasFlag("infinite_stock") : clientInfiniteStock.getAsBoolean();
   }

   public static boolean sleepAnytime() {
      EffectManager manager = EffectManager.current();
      return manager != null && manager.hasFlag("youtubers_sleep_schedule");
   }

   public static boolean gliderActive() {
      EffectManager manager = EffectManager.current();
      return manager != null ? manager.hasFlag("glider") : clientGlider.getAsBoolean();
   }

   public static void ateFood(ServerPlayer player, ItemStack food) {
      EffectManager manager = EffectManager.current();
      if (manager != null) {
         try {
            manager.onFoodEaten(player, food);
         } catch (Throwable var4) {
         }
      }
   }

   public static void clientAction(ServerPlayer player, String action) {
      EffectManager manager = EffectManager.current();
      if (manager != null) {
         try {
            manager.onClientAction(player, action);
         } catch (Throwable var4) {
         }
      }
   }

   public static void clicked(ServerPlayer player) {
      EffectManager manager = EffectManager.current();
      if (manager != null) {
         try {
            manager.onClick(player);
         } catch (Throwable var3) {
         }
      }
   }

   public static void chickenTick(Chicken chicken) {
      if (chicken.tickCount % 20 == 0 && chicken.entityTags().contains("wildcards_diamond_chicken")) {
         EffectManager manager = EffectManager.current();
         if (manager != null) {
            try {
               manager.chickenTick(chicken);
            } catch (Throwable var3) {
            }
         }
      }
   }

   public static boolean emptyHandUse(ServerPlayer player, InteractionHand hand) {
      EffectManager manager = EffectManager.current();
      if (manager == null) {
         return false;
      }

      try {
         return manager.emptyHandUse(player, hand);
      } catch (Throwable t) {
         return false;
      }
   }

   public static void eatStart(ServerPlayer player, ItemStack food) {
      EffectManager manager = EffectManager.current();
      if (manager != null) {
         try {
            manager.beginEat(player, food);
         } catch (Throwable var4) {
         }
      }
   }

   public static void eatEnd() {
      EffectManager manager = EffectManager.current();
      if (manager != null) {
         manager.endEat();
      }
   }

   public static boolean smashes(Item item, LivingEntity attacker) {
      if (!(item instanceof MaceItem) && attacker instanceof ServerPlayer) {
         EffectManager manager = EffectManager.current();
         if (manager == null) {
            return false;
         }

         try {
            return manager.hasFlag("smash_bros");
         } catch (Throwable t) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static float smashBonus(Entity victim, float damage, DamageSource source) {
      return Items.MACE.getAttackDamageBonus(victim, damage, source) * (damage / 6.0F);
   }

   public static boolean emeraldHit(Snowball ball, Entity target) {
      try {
         return EmeraldSplashEffect.hit(ball, target);
      } catch (Throwable t) {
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
      } catch (Throwable t) {
         return false;
      }
   }

   public static void arrowHit(AbstractArrow arrow, Entity target, Vec3 at, float damage) {
      EffectManager manager = EffectManager.current();
      if (manager != null) {
         try {
            manager.onArrowHit(arrow, target, at, damage);
         } catch (Throwable var6) {
         }
      }
   }

   public static boolean soaksCrystalHit(EndCrystal crystal, ServerLevel level, DamageSource source) {
      EffectManager manager = EffectManager.current();
      if (manager == null) {
         return false;
      }

      try {
         return manager.soaksCrystalHit(crystal, level, source);
      } catch (Throwable t) {
         return false;
      }
   }

   public static void releaseUse(ServerPlayer player, ItemStack stack, int ticksHeld) {
      EffectManager manager = EffectManager.current();
      if (manager != null) {
         try {
            manager.onReleaseUse(player, stack, ticksHeld);
         } catch (Throwable var5) {
         }
      }
   }

   public static boolean blocksSpearCharge(LivingEntity user) {
      EffectManager manager = EffectManager.current();
      if (manager != null) {
         try {
            return manager.blocksSpearCharge(user);
         } catch (Throwable t) {
            return false;
         }
      } else {
         Predicate<LivingEntity> client = clientSpearChargeBlock;
         return client != null && client.test(user);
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
      return manager != null && !(amount <= 0.0F) ? (float)(amount * manager.exhaustionMultiplier()) : amount;
   }

   public static int modifyFood(int food) {
      EffectManager manager = EffectManager.current();
      return manager != null && food > 0 ? Math.max(1, (int)Math.round(food * manager.foodMultiplier())) : food;
   }

   public static float modifySaturation(float saturation) {
      EffectManager manager = EffectManager.current();
      return manager != null && !(saturation <= 0.0F) ? (float)(saturation * manager.foodMultiplier()) : saturation;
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
         return speed == 1.0 ? ticks : (int)Math.ceil(ticks / speed);
      } catch (Throwable t) {
         return ticks;
      }
   }

   public static boolean freeArrow(LivingEntity shooter, ItemStack projectile) {
      EffectManager manager = EffectManager.current();
      if (manager != null && shooter instanceof ServerPlayer && projectile.is(ItemTags.ARROWS)) {
         try {
            return ThreadLocalRandom.current().nextDouble() < manager.freeArrowChance();
         } catch (Throwable t) {
            return false;
         }
      } else {
         return false;
      }
   }

   public static int modifyDurability(int amount) {
      EffectManager manager = EffectManager.current();
      if (manager != null && amount > 0) {
         double scaled = amount * manager.durabilityMultiplier();
         int whole = (int)Math.floor(scaled);
         if (ThreadLocalRandom.current().nextDouble() < scaled - whole) {
            whole++;
         }

         return Math.max(0, whole);
      } else {
         return amount;
      }
   }

   public static ItemInstance withSilkTouch(ItemInstance tool, ServerLevel level, Entity breaker) {
      EffectManager manager = EffectManager.current();
      if (manager != null && manager.silkTouch() && breaker instanceof ServerPlayer) {
         try {
            if (tool instanceof ItemStack stack) {
               ItemStack copy = stack.isEmpty() ? new ItemStack(Items.STICK) : stack.copy();
               Registry<Enchantment> enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
               copy.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
               return copy;
            } else {
               return tool;
            }
         } catch (Throwable t) {
            return tool;
         }
      } else {
         return tool;
      }
   }

   public static float modifySpread(Entity owner, float uncertainty) {
      EffectManager manager = EffectManager.current();
      return manager != null && !(uncertainty <= 0.0F) && owner instanceof ServerPlayer ? (float)(uncertainty * manager.projectileSpread()) : uncertainty;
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
         } else if (!manager.hasFlag("illager_truce")) {
            return target;
         } else if (!IllagerTruceEffect.isIllager(mob.getType())) {
            return target;
         } else {
            return IllagerTruceEffect.provoked(mob, target) ? target : null;
         }
      } catch (Throwable t) {
         return target;
      }
   }
}
