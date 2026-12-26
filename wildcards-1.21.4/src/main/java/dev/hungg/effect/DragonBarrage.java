package dev.hungg.effect;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.phys.Vec3;

public final class DragonBarrage {
   public static final String FLAG = "fireball_barrage";
   private static final double SPEED = 1.5;
   private static final double FAN_DEGREES = 20.0;

   private DragonBarrage() {
   }

   static boolean active() {
      EffectManager manager = EffectManager.current();
      return manager != null && manager.hasFlag("fireball_barrage");
   }

   public static void shoot(ServerLevel level, DragonFireball ball) {
      if (active() && ball.getOwner() instanceof LivingEntity owner) {
         Vec3 var13 = ball.getDeltaMovement();
         faster(ball);

         for (byte side = -1; side <= 1; side += 2) {
            double angle = Math.toRadians(20.0 * side);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            Vec3 turned = new Vec3(var13.x * cos - var13.z * sin, var13.y, var13.x * sin + var13.z * cos);
            DragonFireball extra = new DragonFireball(level, owner, turned);
            extra.snapTo(ball.getX(), ball.getY(), ball.getZ(), 0.0F, 0.0F);
            faster(extra);
            level.addFreshEntity(extra);
         }
      }
   }

   private static void faster(DragonFireball ball) {
      ball.accelerationPower *= 1.5;
      ball.setDeltaMovement(ball.getDeltaMovement().scale(1.5));
   }

   public static boolean passesThrough(Entity projectile, Entity target) {
      return projectile instanceof DragonFireball && (target instanceof EnderDragon || target instanceof EnderDragonPart)
         ? active() || WorldCurse.endCurse()
         : false;
   }
}
