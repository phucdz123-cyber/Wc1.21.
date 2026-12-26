package dev.hungg.effect.types;

import java.util.EnumSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;

final class HorseFollowGoal extends Goal {
   private static final double START_DISTANCE_SQ = 9.0;
   private static final double STOP_DISTANCE_SQ = 4.0;
   private final Mob mob;
   private int repath;

   HorseFollowGoal(Mob mob) {
      this.mob = mob;
      this.setFlags(EnumSet.of(Flag.MOVE));
   }

   private ServerPlayer target() {
      return TheHorseEffect.targetOf(this.mob);
   }

   public boolean canUse() {
      ServerPlayer target = this.target();
      return target != null && !this.mob.isVehicle() && this.mob.level() == target.level() && this.mob.distanceToSqr(target) > 9.0;
   }

   public boolean canContinueToUse() {
      ServerPlayer target = this.target();
      return target != null && !this.mob.isVehicle() && this.mob.level() == target.level() && this.mob.distanceToSqr(target) > 4.0;
   }

   public void start() {
      this.repath = 0;
   }

   public void tick() {
      ServerPlayer target = this.target();
      if (target != null && --this.repath <= 0) {
         this.repath = 10;
         this.mob.getNavigation().moveTo(target, 1.0);
      }
   }

   public void stop() {
      this.mob.getNavigation().stop();
   }
}
