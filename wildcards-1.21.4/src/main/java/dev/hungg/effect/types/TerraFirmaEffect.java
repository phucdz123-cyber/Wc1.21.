package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Guardian;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.Level;

public final class TerraFirmaEffect extends Effect implements Hooks.EntityLoad, Hooks.Ticking {
   public static final String GOLEM_TAG = "wildcards_terra_golem";
   private static final String ROLLED_TAG = "wildcards_terra_rolled";
   private static final double NEARBY_RANGE_SQR = 1024.0;
   private static final double CLEANUP_RANGE_SQR = 16384.0;
   private static final int WORK_PER_TICK = 32;
   private static final int MAX_QUEUE = 256;
   private final double chance;
   private final int minY;
   private final int maxNearby;
   private final ArrayDeque<Mob> pending = new ArrayDeque<>();
   private final Set<IronGolem> golems = new HashSet<>();

   private TerraFirmaEffect(String key, double chance, int minY, int maxNearby) {
      super(key);
      this.chance = chance;
      this.minY = minY;
      this.maxNearby = maxNearby;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new TerraFirmaEffect(key, f.number("chance", 0.5, 0.0, 1.0), f.integer("min_y", 63, -64, 400), f.integer("max_nearby", 8, 1, 100));
   }

   static boolean replaceable(Mob mob) {
      if (mob.getType().getCategory() != MobCategory.MONSTER) {
         return false;
      } else {
         return !(mob instanceof EnderDragon)
               && !(mob instanceof WitherBoss)
               && !(mob instanceof Warden)
               && !(mob instanceof Guardian)
               && !(mob instanceof Raider)
            ? !mob.isPassenger() && !mob.isVehicle() && !mob.hasCustomName() && !mob.isPersistenceRequired()
            : false;
      }
   }

   private boolean onLand(ServerLevel level, Mob mob) {
      BlockPos pos = mob.blockPosition();
      if (level.dimension() != Level.OVERWORLD || pos.getY() <= this.minY || mob.isInWater()) {
         return false;
      }

      if (!level.hasChunkAt(pos)) {
         return false;
      }

      if (level.getBiome(pos).is(BiomeTags.IS_OCEAN)) {
         return false;
      }

      BlockPos below = pos.below();
      return !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
   }

   @Override
   public void onEntityLoad(EffectContext ctx, Entity entity) {
      if (entity instanceof IronGolem golem) {
         if (golem.entityTags().contains("wildcards_terra_golem")) {
            this.golems.add(golem);
         }
      } else {
         if (entity instanceof Mob mob
            && this.pending.size() < 256
            && mob.getType().getCategory() == MobCategory.MONSTER
            && !mob.entityTags().contains("wildcards_terra_rolled")) {
            this.pending.add(mob);
         }
      }
   }

   @Override
   public void tick(EffectContext ctx) {
      for (int work = 0; work < 32; work++) {
         Mob mob = this.pending.poll();
         if (mob == null) {
            break;
         }

         this.handle(mob);
      }

      if (ctx.gameTime() % 200L == 0L) {
         this.cleanUp(ctx);
      }
   }

   private void handle(Mob mob) {
      if (!mob.isRemoved() && mob.isAlive() && mob.level() instanceof ServerLevel level && replaceable(mob) && this.onLand(level, mob)) {
         mob.addTag("wildcards_terra_rolled");
         if (mob.getRandom().nextDouble() < this.chance) {
            this.replace(level, mob);
         }
      }
   }

   private void replace(ServerLevel level, Mob mob) {
      int near = 0;

      for (IronGolem g : this.golems) {
         if (!g.isRemoved() && g.level() == level && g.distanceToSqr(mob) < 1024.0) {
            near++;
         }
      }

      if (near < this.maxNearby) {
         IronGolem golem = (IronGolem)EntityTypes.IRON_GOLEM.create(level, EntitySpawnReason.EVENT);
         if (golem != null) {
            golem.snapTo(mob.getX(), mob.getY(), mob.getZ(), mob.getYRot(), 0.0F);
            if (level.noCollision(golem)) {
               golem.addTag("wildcards_terra_golem");
               this.golems.add(golem);
               if (!level.addFreshEntity(golem)) {
                  this.golems.remove(golem);
               } else {
                  level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY() + 1.0, mob.getZ(), 12, 0.4, 0.6, 0.4, 0.02);
                  mob.discard();
               }
            }
         }
      }
   }

   private void cleanUp(EffectContext ctx) {
      List<ServerPlayer> players = ctx.players();
      this.golems.removeIf(golem -> {
         if (golem.isRemoved()) {
            return true;
         }

         for (ServerPlayer p : players) {
            if (p.level() == golem.level() && p.distanceToSqr(golem) < 16384.0) {
               return false;
            }
         }

         golem.discard();
         return true;
      });
   }

   @Override
   public void remove(EffectContext ctx) {
      this.pending.clear();
      this.golems.clear();
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.percent(this.chance));
   }
}
