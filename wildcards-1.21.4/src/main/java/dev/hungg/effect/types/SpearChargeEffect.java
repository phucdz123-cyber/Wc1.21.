package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.Wildcards;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class SpearChargeEffect extends Effect implements Hooks.Ticking, Hooks.ReleaseUse {
   private static final SpearChargeEffect.Tier[] TIERS = new SpearChargeEffect.Tier[]{
      new SpearChargeEffect.Tier(20, 1.5, 1.0, 6.0, 0.5F),
      new SpearChargeEffect.Tier(60, 3.0, 1.5, 10.0, 0.9F),
      new SpearChargeEffect.Tier(120, 6.0, 2.0, 18.0, 1.4F),
      new SpearChargeEffect.Tier(200, 10.0, 3.0, 30.0, 2.0F)
   };
   private final int durabilityCost;
   private final int cooldownTicks;

   private SpearChargeEffect(String key, int durabilityCost, int cooldownTicks) {
      super(key);
      this.durabilityCost = durabilityCost;
      this.cooldownTicks = cooldownTicks;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new SpearChargeEffect(key, f.integer("durability_cost", 150, 0, 100000), f.integer("cooldown_seconds", 15, 0, 3600) * 20);
   }

   private static int tierOf(int ticksHeld) {
      int tier = -1;

      for (int i = 0; i < TIERS.length; i++) {
         if (ticksHeld >= TIERS[i].ticks) {
            tier = i;
         }
      }

      return tier;
   }

   @Override
   public void tick(EffectContext ctx) {
      for (ServerPlayer player : ctx.players()) {
         if (player.isUsingItem() && player.getUseItem().has(DataComponents.KINETIC_WEAPON)) {
            int held = player.getTicksUsingItem();
            int tier = tierOf(held);
            if (tier >= 0) {
               ServerLevel level = player.level();
               if (held == TIERS[tier].ticks) {
                  milestone(level, player, tier);
               }

               chargeParticles(level, player, tier, held);
            }
         }
      }
   }

   private static void milestone(ServerLevel level, ServerPlayer player, int tier) {
      level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 1.2F, TIERS[tier].pitch);
      Vec3 hand = handPosition(player);
      level.sendParticles(ParticleTypes.FIREWORK, hand.x, hand.y, hand.z, 10 + tier * 8, 0.25, 0.25, 0.25, 0.08);
      if (tier >= 1) {
         outwardRing(level, player.position().add(0.0, 0.15, 0.0), new Vec3(0.0, 1.0, 0.0), 6 + tier * 6, 0.18 + tier * 0.04);
      }

      if (tier == 3) {
         level.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2F, 2.0F);
         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hand.x, hand.y, hand.z, 30, 0.4, 0.4, 0.4, 0.2);
      }
   }

   private static void chargeParticles(ServerLevel level, ServerPlayer player, int tier, int held) {
      if (held % 3 == 0) {
         Vec3 hand = handPosition(player);
         level.sendParticles(ParticleTypes.FIREWORK, hand.x, hand.y, hand.z, 2 + tier * 2, 0.2, 0.2, 0.2, 0.02);
         if (tier >= 1 && held % 9 == 0) {
            outwardRing(level, player.position().add(0.0, 0.15, 0.0), new Vec3(0.0, 1.0, 0.0), 6 + tier * 3, 0.1 + tier * 0.03);
         }

         if (tier >= 2) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, hand.x, hand.y, hand.z, 1 + tier, 0.25, 0.25, 0.25, 0.1);
         }

         if (tier == 3) {
            level.sendParticles(ParticleTypes.END_ROD, hand.x, hand.y, hand.z, 3, 0.3, 0.3, 0.3, 0.03);
         }
      }
   }

   private static Vec3 handPosition(ServerPlayer player) {
      Vec3 look = player.getLookAngle();
      Vec3 right = look.cross(new Vec3(0.0, 1.0, 0.0));
      right = right.lengthSqr() < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : right.normalize();
      boolean rightHand = player.getUsedItemHand() == InteractionHand.MAIN_HAND == (player.getMainArm() == HumanoidArm.RIGHT);
      return player.getEyePosition().add(look.scale(0.9)).add(right.scale(rightHand ? 0.35 : -0.35)).add(0.0, -0.3, 0.0);
   }

   private static void outwardRing(ServerLevel level, Vec3 center, Vec3 axis, int points, double speed) {
      Vec3 u = axis.cross(Math.abs(axis.y) > 0.9 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0)).normalize();
      Vec3 v = axis.cross(u).normalize();

      for (int i = 0; i < points; i++) {
         double angle = i * Math.PI * 2.0 / points;
         Vec3 dir = u.scale(Math.cos(angle)).add(v.scale(Math.sin(angle)));
         level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 0, dir.x, dir.y, dir.z, speed);
      }
   }

   @Override
   public void onReleaseUse(EffectContext ctx, ServerPlayer player, ItemStack stack, int ticksHeld) {
      if (stack.has(DataComponents.KINETIC_WEAPON)) {
         int tier = tierOf(ticksHeld);
         if (tier >= 0) {
            this.cast(player, stack, tier);
         }
      }
   }

   private void cast(ServerPlayer player, ItemStack stack, int tierIndex) {
      SpearChargeEffect.Tier tier = TIERS[tierIndex];
      ServerLevel level = player.level();
      InteractionHand hand = player.getUsedItemHand();
      Vec3 look = player.getLookAngle();
      Vec3 start = player.getEyePosition().add(look.scale(0.6));
      double length = tier.length;
      Vec3 end = start.add(look.scale(length));
      BlockHitResult wall = level.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, player));
      if (wall.getType() != Type.MISS) {
         end = wall.getLocation();
         length = start.distanceTo(end);
      }

      float damage = (float)((baseDamage(player, stack) + 1.0) * tier.damage);
      DamageSource source = level.damageSources().source(DamageTypes.SPEAR, player);
      int hits = 0;

      for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(start, end).inflate(tier.radius))) {
         if (target != player
            && target != player.getVehicle()
            && target.isAlive()
            && !target.isSpectator()
            && !(target instanceof TamableAnimal pet && pet.isTame())) {
            double along = Mth.clamp(target.getBoundingBox().getCenter().subtract(start).dot(look), 0.0, length);
            Vec3 nearest = start.add(look.scale(along));
            if (!(target.getBoundingBox().distanceToSqr(nearest) > tier.radius * tier.radius) && target.hurtServer(level, source, damage)) {
               hits++;
               Vec3 push = look.scale(0.4 + 0.25 * tierIndex);
               target.push(push.x, 0.25, push.z);
            }
         }
      }

      Wildcards.LOGGER
         .info(
            "Longinus: {} released tier {} ({} damage each, length {}) and hit {} targets",
            new Object[]{player.getName().getString(), tierIndex + 1, damage, Math.round(length), hits}
         );
      castEffects(level, player, start, end, look, length, tier, tierIndex);
      if (tierIndex == TIERS.length - 1) {
         if (this.cooldownTicks > 0) {
            player.getCooldowns().addCooldown(stack, this.cooldownTicks);
         }

         if (this.durabilityCost > 0) {
            stack.hurtAndBreak(this.durabilityCost, player, hand);
         }
      }
   }

   private static double baseDamage(ServerPlayer player, ItemStack stack) {
      double[] damage = new double[]{player.getAttribute(Attributes.ATTACK_DAMAGE).getBaseValue()};
      stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
         if (attribute.is(Attributes.ATTACK_DAMAGE) && modifier.operation() == Operation.ADD_VALUE) {
            damage[0] += modifier.amount();
         }
      });
      return damage[0];
   }

   private static void castEffects(
      ServerLevel level, ServerPlayer player, Vec3 start, Vec3 end, Vec3 look, double length, SpearChargeEffect.Tier tier, int tierIndex
   ) {
      BlockPos pos = player.blockPosition();
      level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.PLAYERS, 1.0F + tierIndex, 1.1F - tierIndex * 0.15F);
      level.playSound(null, pos, (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.0F, 1.3F - tierIndex * 0.2F);
      if (tierIndex >= 1) {
         level.playSound(null, pos, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 1.0F + tierIndex * 0.5F, 1.2F - tierIndex * 0.15F);
      }

      if (tierIndex >= 2) {
         level.playSound(null, pos, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 2.0F, 0.9F);
      }

      double spread = tier.radius * 0.4;
      int boomEvery = tierIndex == 3 ? 3 : 5;

      for (int step = 0; step <= length; step++) {
         Vec3 p = start.add(look.scale(step));
         level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 3 + tierIndex * 2, spread, spread, spread, 0.08);
         level.sendParticles(ParticleTypes.END_ROD, p.x, p.y, p.z, 2 + tierIndex, spread, spread, spread, 0.03);
         if (tierIndex >= 1) {
            level.sendParticles(ParticleTypes.FIREWORK, p.x, p.y, p.z, 2, spread, spread, spread, 0.04);
         }

         if (tierIndex >= 2 && step % boomEvery == 0) {
            level.sendParticles(ParticleTypes.GUST, p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
         }

         if (step % 4 == 0) {
            outwardRing(level, p, look, (int)Math.round(tier.radius * 8.0), tier.radius / 9.0);
         }
      }

      if (tierIndex >= 1) {
         level.sendParticles(ParticleTypes.EXPLOSION, end.x, end.y, end.z, 1, 0.0, 0.0, 0.0, 0.0);
      }

      if (tierIndex == 3) {
         level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, end.x, end.y, end.z, 1, 0.0, 0.0, 0.0, 0.0);
         visualLightning(level, end);
         visualLightning(level, start.add(look.scale(length / 2.0)));
      }
   }

   private static void visualLightning(ServerLevel level, Vec3 at) {
      if (level.isPositionEntityTicking(BlockPos.containing(at))) {
         LightningBolt bolt = (LightningBolt)EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.EVENT);
         if (bolt != null) {
            bolt.setVisualOnly(true);
            bolt.snapTo(at.x, at.y, at.z);
            level.addFreshEntity(bolt);
         }
      }
   }

   private record Tier(int ticks, double damage, double radius, double length, float pitch) {
   }
}
