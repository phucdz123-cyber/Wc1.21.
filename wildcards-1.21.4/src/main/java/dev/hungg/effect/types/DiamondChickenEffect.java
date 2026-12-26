package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.item.Items;

public final class DiamondChickenEffect extends Effect implements Hooks.EntityLoad, Hooks.ChickenTick {
   public static final String DIAMOND_TAG = "wildcards_diamond_chicken";
   private static final String ROLLED_TAG = "wildcards_chicken_rolled";
   private final double chance;
   private final int layTicks;

   private DiamondChickenEffect(String key, double chance, int layTicks) {
      super(key);
      this.chance = chance;
      this.layTicks = layTicks;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new DiamondChickenEffect(key, f.number("chance", 0.02, 0.0, 1.0), f.integer("lay_seconds", 60, 1, 100000) * 20);
   }

   @Override
   public void onEntityLoad(EffectContext ctx, Entity entity) {
      if (entity instanceof Chicken chicken && !chicken.entityTags().contains("wildcards_chicken_rolled")) {
         chicken.addTag("wildcards_chicken_rolled");
         if (!(chicken.getRandom().nextDouble() >= this.chance)) {
            chicken.addTag("wildcards_diamond_chicken");
            chicken.setGlowingTag(true);
         }
      }
   }

   @Override
   public void onChickenTick(EffectContext ctx, Chicken chicken) {
      long phase = Math.floorMod(chicken.getUUID().hashCode(), this.layTicks / 20) * 20L;
      if (chicken.tickCount > 0 && (chicken.tickCount - phase) % this.layTicks == 0L && !chicken.isBaby() && chicken.isAlive()) {
         if (chicken.level() instanceof ServerLevel level) {
            chicken.spawnAtLocation(level, Items.DIAMOND);
            level.playSound(null, chicken.blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.NEUTRAL, 1.0F, 1.6F);
            level.sendParticles(ParticleTypes.END_ROD, chicken.getX(), chicken.getY() + 0.5, chicken.getZ(), 10, 0.3, 0.3, 0.3, 0.05);
         }
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.percent(this.chance), Fmt.num(this.layTicks / 20.0));
   }
}
