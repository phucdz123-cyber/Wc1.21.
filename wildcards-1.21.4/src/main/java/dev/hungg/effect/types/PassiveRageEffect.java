package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.mixin.MobAccessor;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

public final class PassiveRageEffect extends Effect implements Hooks.EntityLoad {
   private final double chance;
   private final float damage;

   private PassiveRageEffect(String key, double chance, float damage) {
      super(key);
      this.chance = chance;
      this.damage = damage;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new PassiveRageEffect(key, Math.min(1.0, Params.sum(key, applications, "chance", 0.0, 1.0)), (float)f.number("damage", 2.0, 0.0, 100.0));
   }

   @Override
   public void apply(EffectContext ctx) {
      for (ServerLevel level : ctx.server().getAllLevels()) {
         for (Entity entity : level.getAllEntities()) {
            this.enrage(entity);
         }
      }
   }

   @Override
   public void onEntityLoad(EffectContext ctx, Entity entity) {
      this.enrage(entity);
   }

   static double share(UUID id) {
      long h = id.getMostSignificantBits() * -7046029254386353131L ^ id.getLeastSignificantBits();
      h ^= h >>> 33;
      h *= -49064778989728563L;
      h ^= h >>> 33;
      h *= -4265267296055464877L;
      h ^= h >>> 33;
      return (h >>> 11) * 1.110223E-16F;
   }

   private void enrage(Entity entity) {
      if (entity instanceof Animal animal && !(entity instanceof Enemy) && !(entity instanceof NeutralMob) && !TheHorseEffect.isTheHorse(entity)) {
         if (!(share(entity.getUUID()) >= this.chance)) {
            GoalSelector goals = ((MobAccessor)animal).wildcards$goalSelector();

            for (WrappedGoal wrapped : goals.getAvailableGoals()) {
               if (wrapped.getGoal() instanceof PassiveRageEffect.RageGoal) {
                  return;
               }
            }

            goals.addGoal(1, new PassiveRageEffect.RageGoal(animal, this.damage));
         }
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.percent(this.chance));
   }

   private static final class RageGoal extends Goal {
      private final Animal mob;
      private final float damage;
      private Player target;
      private int cooldown;

      RageGoal(Animal mob, float damage) {
         this.mob = mob;
         this.damage = damage;
         this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
      }

      public boolean canUse() {
         this.target = this.mob.level().getNearestPlayer(this.mob.getX(), this.mob.getY(), this.mob.getZ(), 16.0, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
         return this.target != null && this.target.isAlive();
      }

      public boolean canContinueToUse() {
         return this.target != null
            && this.target.isAlive()
            && !this.target.isCreative()
            && !this.target.isSpectator()
            && this.mob.distanceToSqr(this.target) < 576.0;
      }

      public void stop() {
         this.target = null;
         this.mob.getNavigation().stop();
      }

      public void tick() {
         if (this.target != null) {
            this.mob.getLookControl().setLookAt(this.target);
            if (this.mob.tickCount % 10 == 0 && this.mob.level() instanceof ServerLevel level) {
               level.sendParticles(
                  ParticleTypes.ANGRY_VILLAGER, this.mob.getX(), this.mob.getY() + this.mob.getBbHeight() + 0.2, this.mob.getZ(), 1, 0.2, 0.1, 0.2, 0.0
               );
            }

            this.mob.getNavigation().moveTo(this.target, 1.3);
            if (this.cooldown > 0) {
               this.cooldown--;
            }

            if (this.cooldown == 0 && this.mob.distanceToSqr(this.target) < 4.0 && this.target instanceof ServerPlayer player) {
               player.hurtServer(player.level(), this.mob.damageSources().mobAttack(this.mob), this.damage);
               this.cooldown = 20;
            }
         }
      }
   }
}
