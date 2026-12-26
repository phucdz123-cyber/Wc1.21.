package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

public final class ReleaseTheKrakenEffect extends Effect implements Hooks.EntityLoad, Hooks.Ticking, Hooks.Loot {
   public static final String ELDER_TAG = "wildcards_kraken";
   private static final double NEARBY_RANGE_SQR = 1024.0;
   private static final int WORK_PER_TICK = 32;
   private static final int MAX_QUEUE = 512;
   private final int maxNearby;
   private final ArrayDeque<AbstractFish> pending = new ArrayDeque<>();
   private final Set<ElderGuardian> elders = new HashSet<>();

   private ReleaseTheKrakenEffect(String key, int maxNearby) {
      super(key);
      this.maxNearby = maxNearby;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new ReleaseTheKrakenEffect(key, f.integer("max_nearby", 6, 1, 100));
   }

   @Override
   public void onEntityLoad(EffectContext ctx, Entity entity) {
      if (entity instanceof ElderGuardian elder) {
         if (elder.entityTags().contains("wildcards_kraken")) {
            this.elders.add(elder);
         }
      } else {
         if (entity instanceof AbstractFish fish && this.pending.size() < 512 && !fish.fromBucket() && !fish.hasCustomName() && !fish.isPersistenceRequired()) {
            this.pending.add(fish);
         }
      }
   }

   @Override
   public void tick(EffectContext ctx) {
      for (int work = 0; work < 32; work++) {
         AbstractFish fish = this.pending.poll();
         if (fish == null) {
            break;
         }

         this.replace(fish);
      }

      if (ctx.gameTime() % 200L == 0L) {
         this.elders.removeIf(Entity::isRemoved);
      }
   }

   private void replace(AbstractFish fish) {
      if (!fish.isRemoved() && fish.isAlive() && fish.level() instanceof ServerLevel level) {
         BlockPos var7 = fish.blockPosition();
         if (level.hasChunkAt(var7) && level.getBiome(var7).is(BiomeTags.IS_OCEAN)) {
            int near = 0;

            for (ElderGuardian e : this.elders) {
               if (!e.isRemoved() && e.level() == level && e.distanceToSqr(fish) < 1024.0) {
                  near++;
               }
            }

            ElderGuardian elder = near >= this.maxNearby ? null : (ElderGuardian)EntityTypes.ELDER_GUARDIAN.create(level, EntitySpawnReason.EVENT);
            if (elder != null) {
               elder.snapTo(fish.getX(), fish.getY(), fish.getZ(), fish.getYRot(), 0.0F);
               boolean roomy = level.noCollision(elder)
                  && level.getFluidState(BlockPos.containing(elder.getX(), elder.getY() + 1.0, elder.getZ())).is(FluidTags.WATER);
               elder.addTag("wildcards_kraken");
               if (roomy) {
                  this.elders.add(elder);
                  if (!level.addFreshEntity(elder)) {
                     this.elders.remove(elder);
                  }
               }
            }

            fish.discard();
         }
      }
   }

   @Override
   public void modifyDrops(EffectContext ctx, LootContext loot, List<ItemStack> drops) {
      Entity victim = (Entity)loot.getOptional(LootContextParams.THIS_ENTITY);
      if (victim != null && victim.entityTags().contains("wildcards_kraken")) {
         drops.removeIf(stack -> stack.is(Items.WET_SPONGE));
      }
   }

   @Override
   public void remove(EffectContext ctx) {
      this.pending.clear();
      this.elders.clear();

      for (ServerLevel level : ctx.server().getAllLevels()) {
         for (ElderGuardian elder : level.getEntities(EntityTypes.ELDER_GUARDIAN, e -> e.entityTags().contains("wildcards_kraken"))) {
            elder.discard();
         }
      }
   }
}
