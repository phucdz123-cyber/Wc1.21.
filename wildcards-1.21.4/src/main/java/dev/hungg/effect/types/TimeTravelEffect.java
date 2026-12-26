package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.EffectManager;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class TimeTravelEffect extends Effect implements Hooks.Ticking, Hooks.HitFilter {
   private static final int SAMPLE_EVERY = 20;
   private static final int MIN_AGE = 60;
   private static final int FREEZE_TICKS = 20;
   private static final Identifier SHADER = Identifier.fromNamespaceAndPath("wildcards", "time_rewind");
   private final int rewindSeconds;
   private final int cooldownTicks;
   private final double below;
   private final Map<UUID, ArrayDeque<TimeTravelEffect.Snapshot>> history = new HashMap<>();
   private final Map<UUID, Long> readyAt = new HashMap<>();
   private final Map<UUID, TimeTravelEffect.Pending> pending = new HashMap<>();

   private TimeTravelEffect(String key, int rewindSeconds, int cooldownTicks, double below) {
      super(key);
      this.rewindSeconds = rewindSeconds;
      this.cooldownTicks = cooldownTicks;
      this.below = below;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new TimeTravelEffect(
         key, f.integer("seconds", 5, 1, 30), (int)Math.round(f.number("cooldown_seconds", 60.0, 0.0, 3600.0) * 20.0), f.number("health_below", 0.5, 0.05, 1.0)
      );
   }

   @Override
   public void tick(EffectContext ctx) {
      long now = ctx.gameTime();
      List<ServerPlayer> players = ctx.players();

      for (ServerPlayer player : players) {
         if (!player.isAlive()) {
            this.history.remove(player.getUUID());
            this.pending.remove(player.getUUID());
         } else {
            if (!this.pending.isEmpty()) {
               TimeTravelEffect.Pending p = this.pending.get(player.getUUID());
               if (p != null) {
                  if (now >= p.goAt()) {
                     this.finish(player, p, now);
                  }
                  continue;
               }
            }

            if ((now + player.getId()) % 20L == 0L) {
               this.sample(player, now);
            }

            if (player.getHealth() < player.getMaxHealth() * this.below) {
               this.tryRewind(ctx, player, now);
            }
         }
      }

      if (now % 400L == 0L && this.history.size() > players.size()) {
         Set<UUID> online = new HashSet<>();

         for (ServerPlayer p : players) {
            online.add(p.getUUID());
         }

         this.history.keySet().retainAll(online);
         this.readyAt.keySet().retainAll(online);
         this.pending.keySet().retainAll(online);
      }
   }

   private void sample(ServerPlayer player, long now) {
      ArrayDeque<TimeTravelEffect.Snapshot> ring = this.history.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
      ResourceKey<Level> dimension = player.level().dimension();
      if (!ring.isEmpty() && ring.peekLast().dimension() != dimension) {
         ring.clear();
      }

      List<MobEffectInstance> effects = player.getActiveEffects().isEmpty()
         ? List.of()
         : player.getActiveEffects().stream().<MobEffectInstance>map(MobEffectInstance::new).toList();
      ring.addLast(
         new TimeTravelEffect.Snapshot(
            dimension, player.position(), player.getYRot(), player.getXRot(), player.getHealth(), player.getAirSupply(), effects, now
         )
      );

      while (ring.size() > this.rewindSeconds + 1) {
         ring.removeFirst();
      }
   }

   private void tryRewind(EffectContext ctx, ServerPlayer player, long now) {
      ArrayDeque<TimeTravelEffect.Snapshot> ring = this.history.get(player.getUUID());
      if (ring != null && !ring.isEmpty() && player.gameMode.isSurvival()) {
         if (this.readyAt.getOrDefault(player.getUUID(), 0L) <= now) {
            TimeTravelEffect.Snapshot old = ring.peekFirst();
            long age = now - old.time();
            if (age >= 60L && !(old.health() < player.getMaxHealth() * this.below)) {
               if (player.level() instanceof ServerLevel level && old.dimension() == level.dimension()) {
                  this.readyAt.put(player.getUUID(), now + this.cooldownTicks);
                  ring.clear();
                  this.pending.put(player.getUUID(), new TimeTravelEffect.Pending(old, now + 20L));
                  player.addPostEffect(SHADER);
                  level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.ILLUSIONER_PREPARE_MIRROR, SoundSource.PLAYERS, 1.0F, 1.0F);
                  int length = 22;
                  player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, length, 9, false, false, false));
                  player.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, length, 128, false, false, false));
                  player.addEffect(new MobEffectInstance(MobEffects.GLOWING, length, 0, false, false, false));
                  player.setDeltaMovement(Vec3.ZERO);
               } else {
                  ring.clear();
               }
            }
         }
      }
   }

   private void finish(ServerPlayer player, TimeTravelEffect.Pending p, long now) {
      this.pending.remove(player.getUUID());
      TimeTravelEffect.Snapshot old = p.target();
      long age = now - old.time();
      player.clearPostEffects();
      EffectManager manager = EffectManager.current();
      if (manager != null) {
         manager.onPlayerReady(player);
      }

      if (player.level() instanceof ServerLevel level) {
         Vec3 var14 = player.position();
         if (old.dimension() == level.dimension() && level.hasChunkAt(BlockPos.containing(old.pos()))) {
            player.stopRiding();
            player.teleportTo(level, old.pos().x, old.pos().y, old.pos().z, Set.of(), old.yRot(), old.xRot(), false);
            burst(level, old.pos());
         }

         burst(level, var14);
         player.setDeltaMovement(Vec3.ZERO);
         player.resetFallDistance();
         player.setRemainingFireTicks(0);
         player.setAirSupply(old.air());
         player.removeAllEffects();

         for (MobEffectInstance e : old.effects()) {
            int left = e.isInfiniteDuration() ? e.getDuration() : e.getDuration() - (int)age;
            if (e.isInfiniteDuration() || left > 0) {
               player.addEffect(new MobEffectInstance(e.getEffect(), left, e.getAmplifier(), e.isAmbient(), e.isVisible(), e.showIcon()));
            }
         }

         player.setHealth(Math.min(old.health(), player.getMaxHealth()));
         this.history.remove(player.getUUID());
      }
   }

   @Override
   public boolean ignoresHit(EffectContext ctx, LivingEntity victim, DamageSource source) {
      return !this.pending.isEmpty() && this.pending.containsKey(victim.getUUID());
   }

   private static void burst(ServerLevel level, Vec3 at) {
      level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 1.0, at.z, 30, 0.4, 0.8, 0.4, 0.1);
      level.playSound(null, at.x, at.y, at.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8F, 0.7F);
   }

   @Override
   public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
      this.history.remove(player.getUUID());
      if (this.pending.remove(player.getUUID()) != null) {
         player.clearPostEffects();
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num(this.rewindSeconds), Fmt.num(this.cooldownTicks / 20.0));
   }

   private record Pending(TimeTravelEffect.Snapshot target, long goAt) {
   }

   private record Snapshot(ResourceKey<Level> dimension, Vec3 pos, float yRot, float xRot, float health, int air, List<MobEffectInstance> effects, long time) {
   }
}
