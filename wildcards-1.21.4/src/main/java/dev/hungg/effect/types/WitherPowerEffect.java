package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class WitherPowerEffect extends Effect implements Hooks.Ticking, Hooks.Damage {
   private static final double CHARGE_BELOW = 0.75;
   private static final double HALF_DAMAGE_BELOW = 0.5;
   private static final int WINDUP_TICKS = 30;
   private static final double SPEED = 0.9;
   private static final double DISTANCE = 10.0;
   private static final int COOLDOWN_TICKS = 300;
   private static final int ESCAPE_TICKS = 60;
   private static final int SCAN_EVERY = 10;
   private static final Map<UUID, WitherPowerEffect.Charge> CHARGES = new HashMap<>();
   private static final Map<UUID, Long> READY_AT = new HashMap<>();

   private WitherPowerEffect(String key) {
      super(key);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new WitherPowerEffect(key);
   }

   public static boolean busy(Mob mob) {
      return !CHARGES.isEmpty() && mob instanceof WitherBoss && CHARGES.containsKey(mob.getUUID());
   }

   @Override
   public float modifyDamage(EffectContext ctx, LivingEntity victim, DamageSource source, float amount) {
      return victim instanceof WitherBoss wither && wither.getHealth() < wither.getMaxHealth() * 0.5 ? amount * 0.5F : amount;
   }

   @Override
   public void tick(EffectContext ctx) {
      long now = ctx.gameTime();
      if (now % 10L == 0L) {
         for (ServerLevel level : ctx.server().getAllLevels()) {
            for (WitherBoss wither : new ArrayList(level.getEntities(EntityTypeTest.forClass(WitherBoss.class), w -> true))) {
               if (!CHARGES.containsKey(wither.getUUID())
                  && wither.isAlive()
                  && wither.getInvulnerableTicks() <= 0
                  && !(wither.getHealth() >= wither.getMaxHealth() * 0.75)
                  && READY_AT.getOrDefault(wither.getUUID(), 0L) <= now) {
                  CHARGES.put(wither.getUUID(), new WitherPowerEffect.Charge(wither));
                  level.playSound(null, wither.getX(), wither.getY(), wither.getZ(), SoundEvents.WITHER_AMBIENT, SoundSource.HOSTILE, 3.0F, 2.0F);
               }
            }
         }
      }

      if (!CHARGES.isEmpty()) {
         Iterator<WitherPowerEffect.Charge> it = CHARGES.values().iterator();

         while (it.hasNext()) {
            WitherPowerEffect.Charge c = it.next();
            WitherBoss wither = c.wither;
            if (!wither.isRemoved() && wither.isAlive() && wither.level() instanceof ServerLevel level) {
               if (this.step(level, c, now)) {
                  wither.noPhysics = false;
                  READY_AT.put(wither.getUUID(), now + 300L);
                  it.remove();
               }
            } else {
               if (!wither.isRemoved()) {
                  wither.noPhysics = false;
               }

               it.remove();
            }
         }
      }
   }

   private boolean step(ServerLevel level, WitherPowerEffect.Charge c, long now) {
      WitherBoss wither = c.wither;
      c.ticks++;
      wither.setAlternativeTarget(0, 0);
      switch (c.phase) {
         case WINDUP:
            wither.setDeltaMovement(Vec3.ZERO);
            if (c.ticks % 2 == 0) {
               level.sendParticles(ParticleTypes.FIREWORK, wither.getX(), wither.getY() + 1.5, wither.getZ(), 6, 1.2, 1.2, 1.2, 0.05);
            }

            if (c.ticks >= 30) {
               c.direction = aim(wither);
               c.phase = WitherPowerEffect.Phase.CHARGE;
               c.ticks = 0;
               wither.noPhysics = true;
            }
            break;
         case CHARGE:
            Vec3 move = c.direction.scale(0.9);
            smash(level, wither, move);
            push(wither, move);
            c.travelled += 0.9;
            if (c.travelled >= 10.0) {
               c.phase = WitherPowerEffect.Phase.ESCAPE;
               c.ticks = 0;
            }
            break;
         case ESCAPE:
            boolean stuck = !level.noCollision(wither, wither.getBoundingBox());
            if (!stuck || c.ticks > 60) {
               wither.setDeltaMovement(Vec3.ZERO);
               return true;
            }

            Vec3 movex = c.direction.scale(0.3);
            smash(level, wither, movex);
            push(wither, movex);
      }

      return false;
   }

   private static void push(WitherBoss wither, Vec3 move) {
      wither.move(MoverType.SELF, move);
      wither.setDeltaMovement(move);
   }

   private static Vec3 aim(WitherBoss wither) {
      LivingEntity target = wither.getTarget();
      Vec3 dir = target != null ? new Vec3(target.getX() - wither.getX(), 0.0, target.getZ() - wither.getZ()) : Vec3.ZERO;
      if (dir.lengthSqr() < 1.0E-4) {
         double yaw = Math.toRadians(wither.getYRot());
         dir = new Vec3(-Math.sin(yaw), 0.0, Math.cos(yaw));
      }

      return dir.normalize();
   }

   private static void smash(ServerLevel level, WitherBoss wither, Vec3 move) {
      if ((Boolean)level.getGameRules().get(GameRules.MOB_GRIEFING)) {
         AABB box = wither.getBoundingBox().minmax(wither.getBoundingBox().move(move));
         boolean broke = false;

         for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
            if (WitherBoss.canDestroy(level.getBlockState(pos)) && level.getBlockState(pos).getDestroySpeed(level, pos) >= 0.0F) {
               broke = level.destroyBlock(pos, true, wither) || broke;
            }
         }

         if (broke && wither.tickCount % 4 == 0) {
            level.levelEvent(null, 1022, wither.blockPosition(), 0);
         }
      }
   }

   @Override
   public void remove(EffectContext ctx) {
      for (WitherPowerEffect.Charge c : CHARGES.values()) {
         c.wither.noPhysics = false;
      }

      CHARGES.clear();
   }

   private static final class Charge {
      final WitherBoss wither;
      WitherPowerEffect.Phase phase = WitherPowerEffect.Phase.WINDUP;
      int ticks;
      Vec3 direction = Vec3.ZERO;
      double travelled;

      Charge(WitherBoss wither) {
         this.wither = wither;
      }
   }

   private enum Phase {
      WINDUP,
      CHARGE,
      ESCAPE;
   }
}
