package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class PeriodicActionEffect extends Effect implements Hooks.Ticking {
   public static final String TANTRUM_TAG = "wildcards_tantrum";
   private final PeriodicActionEffect.Action action;
   private final int interval;
   private final int fuse;
   private final double amount;
   private final String mob;
   private final String effect;
   private final int duration;
   private final int amplifier;
   private Holder<MobEffect> holder;
   private EntityType<?> mobType;

   private PeriodicActionEffect(
      String key, PeriodicActionEffect.Action action, int interval, int fuse, double amount, String mob, String effect, int duration, int amplifier
   ) {
      super(key);
      this.action = action;
      this.interval = interval;
      this.fuse = fuse;
      this.amount = amount;
      this.mob = mob;
      this.effect = effect;
      this.duration = duration;
      this.amplifier = amplifier;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      PeriodicActionEffect.Action action = f.enumValue("action", PeriodicActionEffect.Action.class);
      int base = f.integer("interval_ticks", 200, 20, 20000000);
      int floor = f.integer("min_interval_ticks", 40, 1, 20000000);
      int fuse = f.integer("fuse_ticks", 80, 1, 1200);
      double amount = f.number("amount", defaultAmount(action), 0.0, 10000.0);
      String mob = f.string("mob", "minecraft:zombie");
      String effect = f.string("effect", "minecraft:slowness");
      if (action == PeriodicActionEffect.Action.SPAWN_MOB && Params.id(mob) == null) {
         throw new DataException("effect " + key + ": mob: '" + mob + "' is not a valid id");
      }

      if (action == PeriodicActionEffect.Action.POTION && Params.id(effect) == null) {
         throw new DataException("effect " + key + ": effect: '" + effect + "' is not a valid id");
      }

      int duration = f.integer("duration_ticks", 100, 1, 1000000);
      int amplifier = f.integer("amplifier", 0, 0, 255);
      int halvings = stacking == Stacking.INTENSIFY ? Math.min(applications.size() - 1, 30) : 0;
      return new PeriodicActionEffect(key, action, Math.max(floor, base >> halvings), fuse, amount, mob, effect, duration, amplifier);
   }

   private static double defaultAmount(PeriodicActionEffect.Action action) {
      return switch (action) {
         case SPAWN_MOB -> 1.0;
         default -> 1.0;
         case TELEPORT -> 6.0;
         case PUSH -> 1.2;
         case HEAL -> 2.0;
         case FEED -> 2.0;
         case XP -> 5.0;
      };
   }

   public static String checkInGame(JsonObject params) {
      String error = params.has("effect") ? Params.checkMobEffect(params, "effect") : null;
      if (error != null) {
         return error;
      }

      if (params.has("mob") && params.get("mob").isJsonPrimitive()) {
         Identifier id = Params.id(params.get("mob").getAsString());
         if (id != null && BuiltInRegistries.ENTITY_TYPE.get(id).isEmpty()) {
            return "mob: unknown entity type '" + id + "'";
         }
      }

      return null;
   }

   public int intervalTicks() {
      return this.interval;
   }

   @Override
   public void tick(EffectContext ctx) {
      if (ctx.gameTime() % this.interval == 0L) {
         for (ServerPlayer player : ctx.players()) {
            if (player.isAlive() && !player.isSpectator()) {
               this.act(player);
            }
         }
      }
   }

   private void act(ServerPlayer player) {
      ServerLevel level = player.level();
      switch (this.action) {
         case TNT:
            PrimedTnt tnt = new PrimedTnt(level, player.getX(), player.getY(), player.getZ(), null);
            tnt.setFuse(this.fuse);
            tnt.addTag("wildcards_tantrum");
            level.addFreshEntity(tnt);
            break;
         case LIGHTNING:
            LightningBolt bolt = (LightningBolt)EntityTypes.LIGHTNING_BOLT.create(level, EntitySpawnReason.TRIGGERED);
            if (bolt != null) {
               bolt.setPos(player.getX(), player.getY(), player.getZ());
               level.addFreshEntity(bolt);
            }
            break;
         case SPAWN_MOB:
            if (this.mobType == null) {
               this.mobType = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(this.mob));
            }

            int count = (int)Math.min(5.0, Math.max(1.0, this.amount));

            for (int i = 0; i < count; i++) {
               double anglex = player.getRandom().nextDouble() * Math.PI * 2.0;
               BlockPos at = BlockPos.containing(player.getX() + Math.cos(anglex) * 5.0, player.getY(), player.getZ() + Math.sin(anglex) * 5.0);
               this.mobType.spawn(level, at, EntitySpawnReason.TRIGGERED);
            }
            break;
         case DROP_ITEM:
            Inventory inventory = player.getInventory();
            List<Integer> filled = new ArrayList<>();

            for (int i = 0; i < inventory.getContainerSize(); i++) {
               if (!inventory.getItem(i).isEmpty()) {
                  filled.add(i);
               }
            }

            if (!filled.isEmpty()) {
               int slot = filled.get(player.getRandom().nextInt(filled.size()));
               ItemStack dropped = inventory.getItem(slot).copy();
               inventory.setItem(slot, ItemStack.EMPTY);
               ItemEntity item = player.spawnAtLocation(level, dropped);
               if (item != null) {
                  item.setPickUpDelay(100);
               }
            }
            break;
         case TELEPORT:
            double radius = Math.max(1.0, this.amount);
            double dx = (player.getRandom().nextDouble() * 2.0 - 1.0) * radius;
            double dz = (player.getRandom().nextDouble() * 2.0 - 1.0) * radius;
            player.randomTeleport(player.getX() + dx, player.getY(), player.getZ() + dz, true, state -> false);
            break;
         case PUSH:
            double angle = player.getRandom().nextDouble() * Math.PI * 2.0;
            player.push(new Vec3(Math.cos(angle) * this.amount, 0.35, Math.sin(angle) * this.amount));
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            level.playSound(
               null, player.getX(), player.getY(), player.getZ(), (SoundEvent)SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 1.0F, 1.0F
            );
            break;
         case POTION:
            if (this.holder == null) {
               this.holder = Params.mobEffect(this.effect);
            }

            player.addEffect(new MobEffectInstance(this.holder, this.duration, this.amplifier));
            break;
         case HEAL:
            player.heal((float)this.amount);
            break;
         case FEED:
            player.getFoodData().eat((int)Math.round(this.amount), 0.5F);
            break;
         case XP:
            player.giveExperiencePoints((int)Math.round(this.amount));
      }
   }

   @Override
   public List<String> describeArgs() {
      String seconds = Fmt.num(this.interval / 20.0);

      return switch (this.action) {
         case SPAWN_MOB -> List.of(seconds, Fmt.num(Math.min(5.0, Math.max(1.0, this.amount))));
         default -> List.of(seconds);
         case TELEPORT, PUSH, FEED, XP -> List.of(seconds, Fmt.num(this.amount));
         case POTION -> List.of(seconds, Fmt.num(this.duration / 20.0));
         case HEAL -> List.of(seconds, Fmt.num(this.amount));
      };
   }

   public enum Action {
      TNT,
      LIGHTNING,
      SPAWN_MOB,
      DROP_ITEM,
      TELEPORT,
      PUSH,
      POTION,
      HEAL,
      FEED,
      XP;
   }
}
