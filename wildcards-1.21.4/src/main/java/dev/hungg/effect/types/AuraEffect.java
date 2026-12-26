package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.warden.Warden;

public final class AuraEffect extends Effect implements Hooks.Ticking, Hooks.Combat {
   private static final List<AuraEffect.Tier> TIERS = List.of(
      new AuraEffect.Tier(100, 6.0F, 5.0, 0.2F),
      new AuraEffect.Tier(80, 5.0F, 4.5, 0.1F),
      new AuraEffect.Tier(60, 4.0F, 4.0, 0.0F),
      new AuraEffect.Tier(40, 3.0F, 3.5, 0.0F),
      new AuraEffect.Tier(20, 2.0F, 3.0, 0.0F),
      new AuraEffect.Tier(0, 1.0F, 2.0, 0.0F)
   );
   private final int hitGain;
   private final int killGain;
   private final int bossGain;
   private final int threshold;
   private final int hitCooldown;
   private final Map<UUID, ServerBossEvent> bars = new HashMap<>();
   private final Map<UUID, Long> lastHit = new HashMap<>();

   private AuraEffect(String key, int hitGain, int killGain, int bossGain, int threshold, int hitCooldown) {
      super(key);
      this.hitGain = hitGain;
      this.killGain = killGain;
      this.bossGain = bossGain;
      this.threshold = threshold;
      this.hitCooldown = hitCooldown;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      return new AuraEffect(
         key,
         f.integer("hit_gain", 1, 0, 100),
         f.integer("kill_gain", 3, 0, 100),
         f.integer("boss_gain", 100, 0, 200),
         f.integer("threshold", 10, 0, 99),
         f.integer("hit_cooldown_ticks", 12, 0, 1200)
      );
   }

   private AuraEffect.Tier tierFor(int aura) {
      if (aura <= this.threshold) {
         return null;
      }

      for (AuraEffect.Tier t : TIERS) {
         if (aura >= t.from()) {
            return t;
         }
      }

      return null;
   }

   @Override
   public void onDamageDealt(EffectContext ctx, ServerPlayer attacker, LivingEntity victim, DamageSource source, float amount) {
      if (victim instanceof Mob && !(amount <= 0.0F) && !source.is(Aura.DAMAGE)) {
         long now = attacker.level().getGameTime();
         Long last = this.lastHit.get(attacker.getUUID());
         if (last == null || now - last >= this.hitCooldown) {
            this.lastHit.put(attacker.getUUID(), now);
            Aura.add(ctx, attacker.getUUID(), this.hitGain);
         }
      }
   }

   @Override
   public void onKill(EffectContext ctx, ServerPlayer killer, LivingEntity victim) {
      if (victim instanceof Mob) {
         boolean boss = victim instanceof EnderDragon || victim instanceof WitherBoss || victim instanceof ElderGuardian || victim instanceof Warden;
         Aura.add(ctx, killer.getUUID(), boss ? this.bossGain : this.killGain);
      }
   }

   @Override
   public void tick(EffectContext ctx) {
      List<ServerPlayer> players = ctx.players();

      for (ServerPlayer player : players) {
         int aura = Aura.get(ctx, player.getUUID());
         ServerBossEvent bar = this.bars
            .computeIfAbsent(player.getUUID(), id -> new ServerBossEvent(UUID.randomUUID(), Component.empty(), BossBarColor.GREEN, BossBarOverlay.NOTCHED_10));
         if (!bar.getPlayers().contains(player)) {
            bar.addPlayer(player);
         }

         updateBar(bar, aura);
         if (ctx.gameTime() % 20L == 0L && player.isAlive() && !player.isSpectator()) {
            AuraEffect.Tier tier = this.tierFor(aura);
            if (tier != null) {
               this.shockwave(player, tier);
            }
         }
      }

      this.bars.entrySet().removeIf(e -> {
         boolean gone = players.stream().noneMatch(p -> p.getUUID().equals(e.getKey()));
         if (gone) {
            e.getValue().removeAllPlayers();
         }

         return gone;
      });
   }

   private static void updateBar(ServerBossEvent bar, int aura) {
      BossBarColor color = aura >= 100 ? BossBarColor.YELLOW : (aura < 0 ? BossBarColor.RED : BossBarColor.GREEN);
      ChatFormatting text = aura >= 100 ? ChatFormatting.YELLOW : (aura < 0 ? ChatFormatting.RED : ChatFormatting.GREEN);
      bar.setColor(color);
      bar.setProgress(Math.abs(aura) / 100.0F);
      bar.setName(Component.translatable("wildcards.aura.bar", new Object[]{aura}).withStyle(new ChatFormatting[]{text, ChatFormatting.BOLD}));
   }

   private void shockwave(ServerPlayer player, AuraEffect.Tier tier) {
      ServerLevel level = player.level();
      DamageSource source = Aura.damageSource(level, player);
      int hit = 0;

      for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(tier.radius()))) {
         if (mob.isAlive()
            && !(mob.distanceTo(player) > tier.radius())
            && !(mob instanceof TamableAnimal pet && pet.isTame())
            && mob.hurtServer(level, source, tier.damage())) {
            hit++;
         }
      }

      if (hit > 0 && tier.heal() > 0.0F) {
         player.heal(tier.heal() * hit);
      }

      int points = (int)Math.round(tier.radius() * 8.0);
      double speed = tier.radius() / 10.5;

      for (int i = 0; i < points; i++) {
         double angle = i * Math.PI * 2.0 / points;
         level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.15, player.getZ(), 0, Math.cos(angle), 0.0, Math.sin(angle), speed);
      }

      level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.5F, 0.7F + tier.from() / 200.0F);
      if (tier.from() >= 100) {
         level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.4F, 1.0F);
      }
   }

   @Override
   public void remove(EffectContext ctx) {
      this.bars.values().forEach(ServerBossEvent::removeAllPlayers);
      this.bars.clear();
      this.lastHit.clear();
   }

   @Override
   public List<String> describeArgs() {
      return List.of();
   }

   private record Tier(int from, float damage, double radius, float heal) {
   }
}
