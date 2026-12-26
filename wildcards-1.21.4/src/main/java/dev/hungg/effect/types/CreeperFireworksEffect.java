package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.EffectManager;
import dev.hungg.effect.Hooks;
import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.FireworkExplosion.Shape;
import net.minecraft.world.phys.Vec3;

public final class CreeperFireworksEffect extends Effect implements Hooks.Ticking, Hooks.Flag {
   public static final String FLAG = "creeper_fireworks";
   private static final int RISE_TICKS = 26;
   private static final int MAX_SHOWS = 12;
   private static final int BURST_GAP = 4;
   private static final Map<UUID, CreeperFireworksEffect.Show> SHOWS = new HashMap<>();

   private CreeperFireworksEffect(String key) {
      super(key);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new CreeperFireworksEffect(key);
   }

   @Override
   public String flag() {
      return "creeper_fireworks";
   }

   public static boolean busy(Mob mob) {
      return !SHOWS.isEmpty() && mob instanceof Creeper && SHOWS.containsKey(mob.getUUID());
   }

   public static boolean launch(Creeper creeper) {
      EffectManager manager = EffectManager.current();
      if (manager != null && manager.hasFlag("creeper_fireworks") && creeper.level() instanceof ServerLevel level) {
         try {
            if (SHOWS.containsKey(creeper.getUUID())) {
               return true;
            } else if (SHOWS.size() >= 12) {
               level.sendParticles(ParticleTypes.POOF, creeper.getX(), creeper.getY() + 1.0, creeper.getZ(), 12, 0.4, 0.5, 0.4, 0.05);
               creeper.discard();
               return true;
            } else {
               RandomSource random = creeper.getRandom();
               boolean powered = creeper.isPowered();
               double height = (powered ? 24 : 16) + random.nextInt(9);
               Vec3 top = creeper.position().add(0.0, height, 0.0);
               SHOWS.put(creeper.getUUID(), new CreeperFireworksEffect.Show(creeper, level, height, plan(random, top, powered ? 8 : 4)));
               level.playSound(null, creeper.getX(), creeper.getY(), creeper.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.AMBIENT, 4.0F, 0.9F);
               level.playSound(null, creeper.getX(), creeper.getY(), creeper.getZ(), SoundEvents.PARROT_IMITATE_CREEPER, SoundSource.HOSTILE, 3.0F, 1.8F);
               return true;
            }
         } catch (RuntimeException e) {
            SHOWS.remove(creeper.getUUID());
            return false;
         }
      } else {
         return false;
      }
   }

   public static List<CreeperFireworksEffect.Burst> plan(RandomSource random, Vec3 top, int count) {
      List<Shape> deck = new ArrayList<>();
      float hue = random.nextFloat();
      List<CreeperFireworksEffect.Burst> out = new ArrayList<>();
      Vec3 previous = top;
      Shape lastShape = null;

      for (int i = 0; i < count; i++) {
         if (deck.isEmpty()) {
            deck.addAll(List.of(Shape.SMALL_BALL, Shape.LARGE_BALL, Shape.STAR, Shape.BURST));

            do {
               Collections.shuffle(deck, new Random(random.nextLong()));
            } while (deck.get(0) == lastShape);
         }

         Shape shape = deck.remove(0);
         lastShape = shape;
         hue = (hue + 0.382F) % 1.0F;
         out.add(new CreeperFireworksEffect.Burst(spot(random, top, previous), List.of(explosion(random, shape, hue)), 28 + i * 4));
         previous = out.get(out.size() - 1).at();
      }

      hue = (hue + 0.382F) % 1.0F;
      int finaleTick = 30 + count * 4;
      out.add(
         new CreeperFireworksEffect.Burst(
            top.add(0.0, 3.0, 0.0), List.of(new FireworkExplosion(Shape.CREEPER, colors(random, hue, true), fade(random, hue), true, true)), finaleTick
         )
      );
      out.add(
         new CreeperFireworksEffect.Burst(
            top.add(0.0, 9.0, 0.0),
            List.of(new FireworkExplosion(Shape.LARGE_BALL, colors(random, (hue + 0.5F) % 1.0F, true), fade(random, hue + 0.5F), true, true)),
            finaleTick + 9
         )
      );
      return out;
   }

   private static Vec3 spot(RandomSource random, Vec3 top, Vec3 previous) {
      Vec3 best = top;

      for (int tries = 0; tries < 8; tries++) {
         Vec3 candidate = top.add((random.nextDouble() - 0.5) * 16.0, random.nextDouble() * 10.0 - 4.0, (random.nextDouble() - 0.5) * 16.0);
         best = candidate;
         if (candidate.distanceTo(previous) >= 5.0) {
            break;
         }
      }

      return best;
   }

   private static FireworkExplosion explosion(RandomSource random, Shape shape, float hue) {
      return new FireworkExplosion(shape, colors(random, hue, false), fade(random, hue), random.nextInt(100) < 50, random.nextInt(100) < 50);
   }

   private static IntList colors(RandomSource random, float hue, boolean forceTwo) {
      IntList list = new IntArrayList();
      list.add(Mth.hsvToRgb(hue, 0.75F + random.nextFloat() * 0.25F, 0.9F + random.nextFloat() * 0.1F));
      if (forceTwo || random.nextInt(100) < 55) {
         list.add(Mth.hsvToRgb((hue + 0.5F) % 1.0F, 0.8F, 1.0F));
      }

      if (random.nextInt(100) < 15) {
         list.add(Mth.hsvToRgb((hue + 0.25F) % 1.0F, 0.9F, 1.0F));
      }

      return list;
   }

   private static IntList fade(RandomSource random, float hue) {
      IntList list = new IntArrayList();
      if (random.nextInt(100) < 70) {
         list.add(Mth.hsvToRgb((hue + 0.1F + random.nextFloat() * 0.3F) % 1.0F, 0.6F + random.nextFloat() * 0.4F, 0.8F));
      }

      return list;
   }

   @Override
   public void tick(EffectContext ctx) {
      if (!SHOWS.isEmpty()) {
         Iterator<CreeperFireworksEffect.Show> it = SHOWS.values().iterator();

         while (it.hasNext()) {
            CreeperFireworksEffect.Show show = it.next();
            if (this.step(show)) {
               it.remove();
            }
         }
      }
   }

   private boolean step(CreeperFireworksEffect.Show s) {
      ServerLevel level = s.level;
      int t = s.ticks++;
      if (t < 26 && !s.creeper.isRemoved() && s.creeper.isAlive()) {
         double p = (t + 1) / 26.0;
         Vec3 at = s.start.add(Math.sin(t * 0.9) * 0.35 * p, s.height * p * p, Math.cos(t * 0.9) * 0.35 * p);
         s.creeper.noPhysics = true;
         s.creeper.setPos(at);
         s.creeper.setYRot(s.creeper.getYRot() + 47.0F);
         s.creeper.setDeltaMovement(0.0, 0.4, 0.0);
         s.creeper.needsSync = true;
         s.last = at;
         level.sendParticles(ParticleTypes.FIREWORK, at.x, at.y, at.z, 2, 0.12, 0.1, 0.12, 0.03);
         level.sendParticles(ParticleTypes.FLAME, at.x, at.y - 0.2, at.z, 1, 0.05, 0.05, 0.05, 0.02);
         level.sendParticles(ParticleTypes.CLOUD, at.x, at.y - 0.4, at.z, 1, 0.08, 0.08, 0.08, 0.0);
      } else if (!s.popped) {
         s.popped = true;
         if (!s.creeper.isRemoved()) {
            level.playSound(null, s.last.x, s.last.y, s.last.z, SoundEvents.CREEPER_DEATH, SoundSource.HOSTILE, 6.0F, 1.9F);
            level.sendParticles(ParticleTypes.POOF, s.last.x, s.last.y, s.last.z, 10, 0.3, 0.3, 0.3, 0.05);
            s.creeper.noPhysics = false;
            s.creeper.discard();
         }
      }

      for (CreeperFireworksEffect.Burst burst : s.bursts) {
         if (burst.tick() == t) {
            ItemStack stack = new ItemStack(Items.FIREWORK_ROCKET);
            stack.set(DataComponents.FIREWORKS, new Fireworks(3, burst.explosions()));
            FireworkRocketEntity rocket = new FireworkRocketEntity(level, burst.at().x, burst.at().y, burst.at().z, stack);
            rocket.noPhysics = true;
            rocket.setSilent(true);
            rocket.setDeltaMovement(Vec3.ZERO);
            level.addFreshEntity(rocket);
            s.rockets.add(new Object[]{rocket, t + 2, burst});
         }
      }

      Iterator<Object[]> it = s.rockets.iterator();

      while (it.hasNext()) {
         Object[] r = it.next();
         if ((Integer)r[1] <= t) {
            FireworkRocketEntity rocket = (FireworkRocketEntity)r[0];
            CreeperFireworksEffect.Burst burst = (CreeperFireworksEffect.Burst)r[2];
            if (!rocket.isRemoved()) {
               level.broadcastEntityEvent(rocket, (byte)17);
               blast(level, rocket.position(), burst);
               rocket.discard();
            }

            it.remove();
         }
      }

      boolean finished = t > 26 && s.rockets.isEmpty() && t > s.bursts.get(s.bursts.size() - 1).tick();
      if (finished && !s.creeper.isRemoved()) {
         s.creeper.discard();
      }

      return finished;
   }

   private static void blast(ServerLevel level, Vec3 at, CreeperFireworksEffect.Burst burst) {
      RandomSource random = level.getRandom();

      for (FireworkExplosion e : burst.explosions()) {
         boolean large = e.shape() != Shape.SMALL_BALL;
         SoundEvent bang = large ? SoundEvents.FIREWORK_ROCKET_LARGE_BLAST : SoundEvents.FIREWORK_ROCKET_BLAST;
         level.playSound(null, at.x, at.y, at.z, bang, SoundSource.AMBIENT, 8.0F, 0.8F + random.nextFloat() * 0.4F);
         if (e.hasTwinkle()) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.AMBIENT, 8.0F, 0.8F + random.nextFloat() * 0.5F);
         }

         if (e.shape() == Shape.CREEPER) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.VILLAGER_CELEBRATE, SoundSource.NEUTRAL, 6.0F, 1.0F);
         }
      }
   }

   @Override
   public void remove(EffectContext ctx) {
      for (CreeperFireworksEffect.Show s : SHOWS.values()) {
         s.creeper.noPhysics = false;
         s.creeper.discard();

         for (Object[] r : s.rockets) {
            ((FireworkRocketEntity)r[0]).discard();
         }
      }

      SHOWS.clear();
   }

   public record Burst(Vec3 at, List<FireworkExplosion> explosions, int tick) {
   }

   private static final class Show {
      final Creeper creeper;
      final ServerLevel level;
      final Vec3 start;
      final double height;
      final List<CreeperFireworksEffect.Burst> bursts;
      final List<Object[]> rockets = new ArrayList<>();
      Vec3 last;
      int ticks;
      boolean popped;

      Show(Creeper creeper, ServerLevel level, double height, List<CreeperFireworksEffect.Burst> bursts) {
         this.creeper = creeper;
         this.level = level;
         this.start = creeper.position();
         this.last = this.start;
         this.height = height;
         this.bursts = bursts;
      }
   }
}
