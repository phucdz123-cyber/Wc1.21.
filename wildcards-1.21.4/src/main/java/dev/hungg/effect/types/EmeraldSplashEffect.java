package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.Map.Entry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.SwingAnimation;

public final class EmeraldSplashEffect extends Effect implements Hooks.ItemUsed, Hooks.Ticking {
   private static final String TAG = "wildcards_emerald_";
   private static final int HOLD_WINDOW = 6;
   private final int interval;
   private final float damage;
   private final float spread;
   private final Map<UUID, Long> lastPress = new HashMap<>();
   private final Map<UUID, Long> nextShot = new HashMap<>();

   private EmeraldSplashEffect(String key, int interval, float damage, float spread) {
      super(key);
      this.interval = interval;
      this.damage = damage;
      this.spread = spread;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new EmeraldSplashEffect(
         key, f.integer("interval_ticks", 2, 1, 40), (float)f.number("damage", 3.0, 0.5, 100.0), (float)f.number("spread", 2.0, 0.0, 20.0)
      );
   }

   @Override
   public void onItemUsed(EffectContext ctx, ServerPlayer player, InteractionHand hand) {
      if (player.getItemInHand(hand).is(Items.EMERALD) && !player.isSpectator()) {
         long now = ctx.gameTime();
         Long before = this.lastPress.put(player.getUUID(), now);
         if (before == null || before != now) {
            this.throwOne(player);
            if (before != null && now - before <= 6L) {
               this.nextShot.put(player.getUUID(), now + this.interval);
            } else {
               this.nextShot.remove(player.getUUID());
            }
         }
      }
   }

   @Override
   public void tick(EffectContext ctx) {
      if (!this.nextShot.isEmpty()) {
         long now = ctx.gameTime();
         Iterator<Entry<UUID, Long>> it = this.nextShot.entrySet().iterator();

         while (it.hasNext()) {
            Entry<UUID, Long> entry = it.next();
            if (now >= entry.getValue()) {
               it.remove();
               ServerPlayer player = ctx.server().getPlayerList().getPlayer(entry.getKey());
               if (player != null && player.isAlive() && !player.isSpectator()) {
                  this.throwOne(player);
               }
            }
         }
      }
   }

   @Override
   public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
      this.lastPress.remove(player.getUUID());
      this.nextShot.remove(player.getUUID());
   }

   private void throwOne(ServerPlayer player) {
      if (player.level() instanceof ServerLevel level && takeEmerald(player)) {
         Snowball ball = (Snowball)Projectile.spawnProjectileFromRotation(Snowball::new, level, new ItemStack(Items.EMERALD), player, 0.0F, 1.5F, this.spread);
         ball.addTag("wildcards_emerald_" + this.damage);
         level.playSound(null, player.blockPosition(), SoundEvents.BREEZE_SHOOT, SoundSource.PLAYERS, 0.7F, 2.0F);
         player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
      }
   }

   private static boolean takeEmerald(ServerPlayer player) {
      if (player.getAbilities().instabuild) {
         return true;
      }

      for (InteractionHand hand : InteractionHand.values()) {
         ItemStack held = player.getItemInHand(hand);
         if (held.is(Items.EMERALD)) {
            held.shrink(1);
            return true;
         }
      }

      Inventory inventory = player.getInventory();

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         ItemStack stack = inventory.getItem(i);
         if (stack.is(Items.EMERALD)) {
            stack.shrink(1);
            return true;
         }
      }

      return false;
   }

   public static boolean hit(Snowball ball, Entity target) {
      float amount = -1.0F;

      for (String tag : ball.entityTags()) {
         if (tag.startsWith("wildcards_emerald_")) {
            try {
               amount = Float.parseFloat(tag.substring("wildcards_emerald_".length()));
            } catch (NumberFormatException e) {
               amount = 0.0F;
            }
         }
      }

      if (amount < 0.0F) {
         return false;
      }

      if (ball.level() instanceof ServerLevel level && target != ball.getOwner() && amount != 0.0F) {
         DamageSource source = level.damageSources().thrown(ball, ball.getOwner());
         if (target instanceof LivingEntity living) {
            living.damageCooldownTime = 0;
         }

         target.hurtServer(level, source, amount);
         return true;
      } else {
         return true;
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num(20.0 / this.interval), Fmt.num(this.damage));
   }
}
