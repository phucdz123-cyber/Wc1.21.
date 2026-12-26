package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.achievement.Achievements;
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
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.phys.Vec3;

public final class PlotArmorEffect extends Effect implements Hooks.DeathSave, Hooks.HitFilter, Hooks.Ticking {
   private static final String MOD = "wildcards";
   private static final Identifier SPEED_ID = Identifier.fromNamespaceAndPath("wildcards", "plot_armor/speed");
   private static final Identifier JUMP_ID = Identifier.fromNamespaceAndPath("wildcards", "plot_armor/jump");
   private static final Identifier GRAVITY_ID = Identifier.fromNamespaceAndPath("wildcards", "plot_armor/gravity");
   private final int freezeTicks;
   private final double healFraction;
   private final int cooldownTicks;
   private final Map<UUID, Vec3> frozen = new HashMap<>();

   private PlotArmorEffect(String key, int freezeTicks, double healFraction, int cooldownTicks) {
      super(key);
      this.freezeTicks = freezeTicks;
      this.healFraction = healFraction;
      this.cooldownTicks = cooldownTicks;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new PlotArmorEffect(
         key,
         (int)Math.round(f.number("freeze_seconds", 3.0, 0.5, 60.0) * 20.0),
         f.number("heal_fraction", 0.5, 0.05, 1.0),
         (int)Math.round(f.number("cooldown_seconds", 300.0, 0.0, 100000.0) * 20.0)
      );
   }

   private String cooldownKey(UUID id) {
      return this.key() + "/cooldown/" + id;
   }

   private String freezeKey(UUID id) {
      return this.key() + "/freeze/" + id;
   }

   @Override
   public boolean savesFromDeath(EffectContext ctx, LivingEntity entity, DamageSource source) {
      if (entity instanceof ServerPlayer player && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
         long now = ctx.gameTime();
         if (now < ctx.counter(this.cooldownKey(player.getUUID()))) {
            return false;
         }

         ctx.setCounter(this.cooldownKey(player.getUUID()), now + this.cooldownTicks);
         ctx.setCounter(this.freezeKey(player.getUUID()), now + this.freezeTicks);
         this.frozen.put(player.getUUID(), player.position());
         player.setHealth(1.0F);
         player.clearFire();
         player.stopRiding();
         player.stopFallFlying();
         freeze(player);
         player.level().broadcastEntityEvent(player, (byte)35);
         player.connection.send(new ClientboundSetTitlesAnimationPacket(3, Math.max(10, this.freezeTicks - 10), 10));
         player.connection
            .send(
               new ClientboundSetTitleTextPacket(
                  Component.translatable("wildcards.plot_armor.title").withStyle(new ChatFormatting[]{ChatFormatting.GREEN, ChatFormatting.BOLD})
               )
            );
         Achievements.award(player, "plot_armor");
         return true;
      } else {
         return false;
      }
   }

   @Override
   public boolean ignoresHit(EffectContext ctx, LivingEntity victim, DamageSource source) {
      return !this.frozen.isEmpty() && this.frozen.containsKey(victim.getUUID()) && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
   }

   @Override
   public void tick(EffectContext ctx) {
      if (!this.frozen.isEmpty()) {
         long now = ctx.gameTime();
         Iterator<Entry<UUID, Vec3>> it = this.frozen.entrySet().iterator();

         while (it.hasNext()) {
            Entry<UUID, Vec3> entry = it.next();
            UUID id = entry.getKey();
            ServerPlayer player = ctx.server().getPlayerList().getPlayer(id);
            if (player == null) {
               it.remove();
            } else if (!player.isAlive()) {
               unfreeze(player);
               ctx.setCounter(this.freezeKey(id), 0L);
               it.remove();
            } else if (now >= ctx.counter(this.freezeKey(id))) {
               unfreeze(player);
               ctx.setCounter(this.freezeKey(id), 0L);
               player.setHealth((float)Math.max(1.0, player.getMaxHealth() * this.healFraction));
               player.level().playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0F, 1.4F);
               it.remove();
            } else {
               pin(player, entry.getValue());
            }
         }
      }
   }

   @Override
   public void applyToPlayer(EffectContext ctx, ServerPlayer player) {
      if (ctx.counter(this.freezeKey(player.getUUID())) > 0L && this.frozen.putIfAbsent(player.getUUID(), player.position()) == null) {
         freeze(player);
      }
   }

   @Override
   public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
      this.frozen.remove(player.getUUID());
      unfreeze(player);
      ctx.setCounter(this.freezeKey(player.getUUID()), 0L);
   }

   private static void freeze(ServerPlayer player) {
      lock(player, Attributes.MOVEMENT_SPEED, SPEED_ID);
      lock(player, Attributes.JUMP_STRENGTH, JUMP_ID);
      lock(player, Attributes.GRAVITY, GRAVITY_ID);
      stop(player);
   }

   private static void pin(ServerPlayer player, Vec3 spot) {
      stop(player);
      if (player.position().distanceToSqr(spot) > 4.0E-4) {
         player.connection.teleport(new PositionMoveRotation(spot, Vec3.ZERO, 0.0F, 0.0F), Relative.ROTATION);
      }
   }

   private static void stop(ServerPlayer player) {
      player.setDeltaMovement(Vec3.ZERO);
      player.connection.send(new ClientboundSetEntityMotionPacket(player));
   }

   private static void unfreeze(ServerPlayer player) {
      for (Holder<Attribute> attribute : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH, Attributes.GRAVITY)) {
         AttributeInstance instance = player.getAttribute(attribute);
         if (instance != null) {
            instance.removeModifier(SPEED_ID);
            instance.removeModifier(JUMP_ID);
            instance.removeModifier(GRAVITY_ID);
         }
      }
   }

   private static void lock(ServerPlayer player, Holder<Attribute> attribute, Identifier id) {
      AttributeInstance instance = player.getAttribute(attribute);
      if (instance != null) {
         instance.removeModifier(id);
         instance.addTransientModifier(new AttributeModifier(id, -1.0, Operation.ADD_MULTIPLIED_TOTAL));
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num(this.freezeTicks / 20.0), Fmt.percent(this.healFraction), Fmt.num(this.cooldownTicks / 1200.0));
   }
}
