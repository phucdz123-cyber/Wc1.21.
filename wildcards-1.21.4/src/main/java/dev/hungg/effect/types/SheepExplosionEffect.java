package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.Stagger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class SheepExplosionEffect extends Effect implements Hooks.Ticking {
   private final double triggerDistance;
   private final int fuseTicks;
   private final double radius;
   private final float damage;
   private final Map<UUID, SheepExplosionEffect.Fuse> fuses = new HashMap<>();

   private SheepExplosionEffect(String key, JsonFields f) {
      super(key);
      this.triggerDistance = f.number("trigger_distance", 3.0, 0.5, 16.0);
      this.fuseTicks = (int)Math.round(f.number("fuse_seconds", 0.5, 0.05, 10.0) * 20.0);
      this.radius = f.number("radius", 4.0, 1.0, 16.0);
      this.damage = (float)f.number("damage", 10.0, 0.0, 1000.0);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new SheepExplosionEffect(key, Params.fields(key, applications.get(0)));
   }

   @Override
   public void tick(EffectContext ctx) {
      long now = ctx.gameTime();
      Stagger.tick(now);
      if (now % 5L == 0L) {
         for (ServerPlayer player : ctx.players()) {
            if (player.isAlive() && !player.isSpectator() && player.level() instanceof ServerLevel level) {
               for (Sheep sheep : level.getEntitiesOfClass(
                  Sheep.class, player.getBoundingBox().inflate(this.triggerDistance), s -> this.canLight(s) && s.distanceTo(player) <= this.triggerDistance
               )) {
                  this.light(level, sheep, now);
               }
            }
         }
      }

      if (!this.fuses.isEmpty()) {
         List<SheepExplosionEffect.Fuse> due = new ArrayList<>();
         this.fuses.values().removeIf(fusex -> {
            if (!fusex.sheep().isAlive()) {
               return true;
            }

            if (now >= fusex.end()) {
               due.add(fusex);
               return true;
            }

            if (now % 2L == 0L && fusex.sheep().level() instanceof ServerLevel level) {
               Vec3 at = fusex.sheep().position().add(0.0, fusex.sheep().getBbHeight() * 0.6, 0.0);
               level.sendParticles(woolParticle(fusex.sheep()), at.x, at.y, at.z, 3, 0.3, 0.2, 0.3, 0.02);
            }

            return false;
         });

         for (SheepExplosionEffect.Fuse fuse : due) {
            if (fuse.sheep().isAlive() && fuse.sheep().level() instanceof ServerLevel level) {
               this.explode(level, fuse.sheep(), now);
            }
         }
      }
   }

   private boolean canLight(Sheep sheep) {
      return sheep.isAlive() && !sheep.isSheared() && !this.fuses.containsKey(sheep.getUUID());
   }

   private void light(ServerLevel level, Sheep sheep, long now) {
      this.fuses.put(sheep.getUUID(), new SheepExplosionEffect.Fuse(sheep, now + this.fuseTicks));
      Stagger.apply(sheep, this.fuseTicks + 5, now);
      level.playSound(null, sheep.blockPosition(), SoundEvents.CREEPER_PRIMED, SoundSource.NEUTRAL, 0.8F, 1.5F);
   }

   private void explode(ServerLevel level, Sheep sheep, long now) {
      Vec3 center = sheep.position().add(0.0, sheep.getBbHeight() / 2.0F, 0.0);
      sheep.setSheared(true);
      Stagger.release(sheep);
      this.wool(level, sheep, center);

      for (LivingEntity target : level.getEntitiesOfClass(
         LivingEntity.class, sheep.getBoundingBox().inflate(this.radius), e -> e != sheep && e.isAlive() && !e.isSpectator()
      )) {
         if (target instanceof Sheep other) {
            if (this.canLight(other)) {
               this.light(level, other, now);
            }
         } else if (target instanceof Player || target instanceof Mob) {
            double distance = Math.sqrt(target.getBoundingBox().distanceToSqr(center));
            if (!(distance > this.radius)) {
               double power = 1.0 - distance / this.radius;
               target.hurtServer(level, level.damageSources().explosion(sheep, null), (float)(this.damage * power));
               SandVisuals.push(target, center, 0.5 * power);
            }
         }
      }
   }

   private static BlockState woolBlock(Sheep sheep) {
      Block wool = BuiltInRegistries.BLOCK
         .getOptional(Identifier.withDefaultNamespace(sheep.getColor().getName() + "_wool"))
         .orElseGet(() -> (Block)BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace("white_wool")));
      return wool.defaultBlockState();
   }

   private static BlockParticleOption woolParticle(Sheep sheep) {
      return new BlockParticleOption(ParticleTypes.BLOCK, woolBlock(sheep));
   }

   private void wool(ServerLevel level, Sheep sheep, Vec3 center) {
      BlockParticleOption particle = woolParticle(sheep);
      level.sendParticles(particle, center.x, center.y, center.z, 120, this.radius * 0.3, 0.6, this.radius * 0.3, 0.3);

      for (double ring = 1.5; ring <= this.radius; ring += 1.5) {
         int points = (int)(ring * 6.0);

         for (int i = 0; i < points; i++) {
            double angle = i * Math.PI * 2.0 / points;
            double dx = Math.cos(angle);
            double dz = Math.sin(angle);
            level.sendParticles(particle, center.x + dx * ring, center.y - 0.2, center.z + dz * ring, 0, dx, 0.2, dz, 0.4);
         }
      }

      level.sendParticles(ParticleTypes.POOF, center.x, center.y, center.z, 20, this.radius * 0.2, 0.3, this.radius * 0.2, 0.06);
      level.playSound(null, BlockPos.containing(center), (SoundEvent)SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 1.0F, 1.3F);
      level.playSound(null, BlockPos.containing(center), SoundEvents.WOOL_BREAK, SoundSource.NEUTRAL, 1.5F, 0.6F);
      SandVisuals.flyingBlocks(level, center, this.radius, woolBlock(sheep), 10);
   }

   @Override
   public void remove(EffectContext ctx) {
      for (SheepExplosionEffect.Fuse fuse : this.fuses.values()) {
         Stagger.release(fuse.sheep());
      }

      this.fuses.clear();
      super.remove(ctx);
   }

   private record Fuse(Sheep sheep, long end) {
   }
}
