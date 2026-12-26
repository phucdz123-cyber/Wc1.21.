package dev.hungg.effect;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;

public final class Stagger {
   private static final float HEAD_DOWN = 55.0F;
   private static final Map<UUID, Stagger.Entry> STAGGERED = new HashMap<>();

   private Stagger() {
   }

   public static boolean isStaggered(Mob mob) {
      if (STAGGERED.isEmpty()) {
         return false;
      }

      Stagger.Entry e = STAGGERED.get(mob.getUUID());
      return e != null && e.until > mob.level().getGameTime();
   }

   public static boolean apply(LivingEntity target, int ticks, long now) {
      if (target instanceof Mob mob) {
         if (!(mob instanceof EnderDragon) && !(mob instanceof WitherBoss)) {
            STAGGERED.put(mob.getUUID(), new Stagger.Entry(mob, now + ticks));
            freeze(mob);
            return true;
         } else {
            return false;
         }
      } else if (target instanceof ServerPlayer player) {
         player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 4, false, false));
         return true;
      } else {
         return false;
      }
   }

   private static void freeze(Mob mob) {
      mob.getNavigation().stop();
      mob.setZza(0.0F);
      mob.setXxa(0.0F);
      mob.setJumping(false);
      mob.setDeltaMovement(0.0, mob.getDeltaMovement().y, 0.0);
      mob.setXRot(55.0F);
   }

   public static void tick(long now) {
      if (!STAGGERED.isEmpty()) {
         Iterator<Stagger.Entry> it = STAGGERED.values().iterator();

         while (it.hasNext()) {
            Stagger.Entry e = it.next();
            if (!e.mob.isRemoved() && e.until > now) {
               freeze(e.mob);
            } else {
               it.remove();
            }
         }
      }
   }

   public static void release(Mob mob) {
      STAGGERED.remove(mob.getUUID());
   }

   private record Entry(Mob mob, long until) {
   }
}
