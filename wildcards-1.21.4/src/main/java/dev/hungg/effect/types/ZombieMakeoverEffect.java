package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ZombieMakeoverEffect extends Effect implements Hooks.Ticking {
   private static final String DONE_TAG = "wildcards_ph1lza";
   private final int radius;
   private final int interval;

   private ZombieMakeoverEffect(String key, int radius, int interval) {
      super(key);
      this.radius = radius;
      this.interval = interval;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new ZombieMakeoverEffect(key, f.integer("radius", 32, 1, 128), f.integer("interval_ticks", 10, 1, 1200));
   }

   private static boolean isZombie(EntityType<?> type) {
      return type == EntityTypes.ZOMBIE || type == EntityTypes.ZOMBIE_VILLAGER || type == EntityTypes.HUSK || type == EntityTypes.DROWNED;
   }

   @Override
   public void tick(EffectContext ctx) {
      if (ctx.gameTime() % this.interval == 0L) {
         for (ServerPlayer player : ctx.players()) {
            if (player.isAlive() && !player.isSpectator()) {
               for (Zombie zombie : player.level()
                  .getEntitiesOfClass(
                     Zombie.class,
                     player.getBoundingBox().inflate(this.radius),
                     z -> z.isAlive() && isZombie(z.getType()) && !z.entityTags().contains("wildcards_ph1lza")
                  )) {
                  zombie.setBaby(true);
                  zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
                  zombie.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.GOLDEN_CHESTPLATE));
                  zombie.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.GOLDEN_LEGGINGS));
                  zombie.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.GOLDEN_BOOTS));
                  zombie.addTag("wildcards_ph1lza");
               }
            }
         }
      }
   }
}
