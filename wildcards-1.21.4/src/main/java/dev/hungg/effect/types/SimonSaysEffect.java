package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.achievement.Achievements;
import dev.hungg.data.DataException;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class SimonSaysEffect extends Effect implements Hooks.Ticking, Hooks.Click {
   private static final float LOOK_LIMIT = 60.0F;
   private static final double STILL_DISTANCE_SQ = 1.0E-4;
   private final int intervalTicks;
   private final int windowTicks;
   private final float damage;
   private final int stillTicksNeeded;
   private final SimonSaysEffect.Task fixedTask;
   private final int copies;
   private final Map<UUID, SimonSaysEffect.Progress> round = new HashMap<>();
   private SimonSaysEffect.Task task;
   private long roundEnd;
   private long nextRound = -1L;

   private SimonSaysEffect(String key, int intervalTicks, int windowTicks, float damage, int stillTicksNeeded, SimonSaysEffect.Task fixedTask, int copies) {
      super(key);
      this.copies = copies;
      this.intervalTicks = intervalTicks;
      this.windowTicks = windowTicks;
      this.damage = damage;
      this.stillTicksNeeded = stillTicksNeeded;
      this.fixedTask = fixedTask;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      double seconds = f.number("interval_seconds", 30.0, 5.0, 3600.0);
      int interval = (int)Math.max(200L, Math.round(seconds * 20.0));
      int window = (int)Math.round(f.number("window_seconds", 3.0, 1.0, 60.0) * 20.0);
      String named = f.string("task", "random");
      SimonSaysEffect.Task fixed = null;
      if (!named.equals("random")) {
         for (SimonSaysEffect.Task t : SimonSaysEffect.Task.values()) {
            if (t.key.equals(named)) {
               fixed = t;
            }
         }

         if (fixed == null) {
            throw new DataException("effect " + key + ": task: expected random, click_up, click_down, jump, sneak or stay_still, got '" + named + "'");
         }
      }

      return new SimonSaysEffect(
         key,
         interval,
         window,
         (float)f.number("damage", 2.0, 0.0, 100.0),
         (int)Math.round(f.number("still_seconds", 1.0, 0.25, 10.0) * 20.0),
         fixed,
         applications.size()
      );
   }

   @Override
   public void tick(EffectContext ctx) {
      long now = ctx.gameTime();
      if (this.task == null) {
         if (this.nextRound < 0L) {
            this.nextRound = now + this.intervalTicks;
         }

         if (now >= this.nextRound) {
            this.startRound(ctx, now);
         }
      } else {
         for (ServerPlayer player : ctx.players()) {
            SimonSaysEffect.Progress p = this.round.get(player.getUUID());
            if (p != null && !p.done && player.isAlive()) {
               boolean jump = player.getLastClientInput().jump();
               boolean pressed = jump && !p.jumpHeld;
               p.jumpHeld = jump;

               boolean success = switch (this.task) {
                  case JUMP -> pressed;
                  case SNEAK -> player.isShiftKeyDown();
                  case STAY_STILL -> this.still(player, p);
                  default -> false;
               };
               if (success) {
                  this.succeed(player, p);
               }
            }
         }

         if (now >= this.roundEnd) {
            this.endRound(ctx);
         }
      }
   }

   private boolean still(ServerPlayer player, SimonSaysEffect.Progress p) {
      Vec3 pos = player.position();
      if (p.last != null && !(pos.distanceToSqr(p.last) > 1.0E-4)) {
         return ++p.stillTicks >= this.stillTicksNeeded;
      }

      p.last = pos;
      p.stillTicks = 0;
      return false;
   }

   @Override
   public void onClick(EffectContext ctx, ServerPlayer player) {
      if (this.task == SimonSaysEffect.Task.CLICK_UP || this.task == SimonSaysEffect.Task.CLICK_DOWN) {
         SimonSaysEffect.Progress p = this.round.get(player.getUUID());
         if (p != null && !p.done && player.isAlive()) {
            boolean rightWay = this.task == SimonSaysEffect.Task.CLICK_UP ? player.getXRot() <= -60.0F : player.getXRot() >= 60.0F;
            if (rightWay) {
               this.succeed(player, p);
            }
         }
      }
   }

   private void startRound(EffectContext ctx, long now) {
      this.task = this.fixedTask != null
         ? this.fixedTask
         : SimonSaysEffect.Task.values()[ThreadLocalRandom.current().nextInt(SimonSaysEffect.Task.values().length)];
      this.roundEnd = now + this.windowTicks;
      this.nextRound = now + this.intervalTicks;
      this.round.clear();
      Component text = Component.translatable("wildcards.simon." + this.task.key).withStyle(new ChatFormatting[]{ChatFormatting.AQUA, ChatFormatting.BOLD});

      for (ServerPlayer player : ctx.players()) {
         if (player.isAlive() && !player.isSpectator()) {
            SimonSaysEffect.Progress p = new SimonSaysEffect.Progress();
            p.last = player.position();
            p.jumpHeld = player.getLastClientInput().jump();
            this.round.put(player.getUUID(), p);
            show(player, text, this.windowTicks);
            player.level().playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, 0.7F, 1.2F);
         }
      }
   }

   private void endRound(EffectContext ctx) {
      for (ServerPlayer player : ctx.players()) {
         SimonSaysEffect.Progress p = this.round.get(player.getUUID());
         if (p != null && !p.done && player.isAlive() && player.level() instanceof ServerLevel level) {
            player.sendOverlayMessage(Component.translatable("wildcards.simon.fail").withStyle(ChatFormatting.RED));
            level.playSound(null, player.blockPosition(), SoundEvents.VILLAGER_NO, SoundSource.PLAYERS, 0.8F, 1.0F);
            player.hurtServer(level, StillDamageEffect.trueDamage(level), this.damage);
         }
      }

      this.round.clear();
      this.task = null;
   }

   private static void show(ServerPlayer player, Component text, int stay) {
      player.connection.send(new ClientboundSetTitlesAnimationPacket(0, Math.max(5, stay), 6));
      player.connection.send(new ClientboundSetTitleTextPacket(Component.literal(" ")));
      player.connection.send(new ClientboundSetSubtitleTextPacket(text));
   }

   private void succeed(ServerPlayer player, SimonSaysEffect.Progress p) {
      p.done = true;
      show(
         player,
         Component.translatable("wildcards.simon." + this.task.key).withStyle(new ChatFormatting[]{ChatFormatting.GREEN, ChatFormatting.BOLD}),
         (int)Math.max(10L, this.roundEnd - player.level().getGameTime())
      );
      if (Achievements.active("wildcards:enchanting_table_grammar")) {
         Achievements.award(player, "incomprehensible");
      }

      for (int i = 0; i < this.copies; i++) {
         ItemStack reward = rollReward();
         if (!player.getInventory().add(reward) && player.level() instanceof ServerLevel level) {
            player.spawnAtLocation(level, reward);
         }
      }

      player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6F, 1.4F);
   }

   static ItemStack rollReward() {
      double roll = ThreadLocalRandom.current().nextDouble();
      if (roll < 0.7) {
         return new ItemStack(Items.EMERALD);
      } else if (roll < 0.8) {
         return new ItemStack(Items.IRON_INGOT);
      } else if (roll < 0.9) {
         return new ItemStack(Items.DIAMOND);
      } else {
         return roll < 0.95 ? new ItemStack(Items.GOLD_INGOT) : new ItemStack(Items.LAPIS_LAZULI);
      }
   }

   @Override
   public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
      this.round.remove(player.getUUID());
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num(this.intervalTicks / 20.0), Fmt.num(this.windowTicks / 20.0), Fmt.num(this.damage));
   }

   private static final class Progress {
      boolean done;
      boolean jumpHeld;
      int stillTicks;
      Vec3 last;
   }

   private enum Task {
      CLICK_UP("click_up"),
      CLICK_DOWN("click_down"),
      JUMP("jump"),
      SNEAK("sneak"),
      STAY_STILL("stay_still");

      final String key;

      Task(String key) {
         this.key = key;
      }
   }
}
