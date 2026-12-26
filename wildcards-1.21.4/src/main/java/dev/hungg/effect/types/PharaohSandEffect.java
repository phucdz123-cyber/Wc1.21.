package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.achievement.Achievements;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.network.SandStatePayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class PharaohSandEffect extends Effect implements Hooks.Flag, Hooks.Ticking, Hooks.FoodEaten, Hooks.ClientAction, Hooks.Death {
   public static final String FLAG = "pharaohs_curse";
   public static final String[] ACTIONS = new String[]{"pharaoh_spew", "pharaoh_storm", "pharaoh_bullet"};
   private static final int SPEW = 0;
   private static final int STORM = 1;
   private static final int BULLET = 2;
   private static final int SLOW_ONE = 50;
   private static final int SLOW_TWO = 100;
   private static final int HURT_AT = 150;
   private static final int MAX_SAND = 9999;
   private static final double STORM_LAUNCH = 1.6;
   private static final int SPEW_SHELLS = 5;
   private static final double[] SLOW = new double[]{0.5, 0.92, 0.5};
   private static final Identifier CHARGE_SPEED = Identifier.fromNamespaceAndPath("wildcards", "pharaoh/charge_speed");
   private static final Identifier CHARGE_JUMP = Identifier.fromNamespaceAndPath("wildcards", "pharaoh/charge_jump");
   private final int[] cost = new int[3];
   private final float[] damage = new float[3];
   private final int[] chargeTicks = new int[3];
   private final int[] cooldownTicks = new int[3];
   private final double spewRange;
   private final double spewAngle;
   private final double stormRadius;
   private final double bulletRange;
   private final double bulletSpeed;
   private final int passiveTicks;
   private final Map<UUID, long[]> ready = new HashMap<>();
   private final Map<UUID, PharaohSandEffect.Charge> charging = new HashMap<>();
   private final List<PharaohSandEffect.Burst> bursts = new ArrayList<>();
   private final List<PharaohSandEffect.Bullet> bullets = new ArrayList<>();
   private final Map<UUID, Long> overSince = new HashMap<>();
   private final Map<UUID, Long> nextPassive = new HashMap<>();
   private final Map<UUID, Long> lastDenied = new HashMap<>();

   private PharaohSandEffect(String key, JsonFields f) {
      super(key);
      this.cost[0] = f.integer("spew_cost", 20, 1, 1000);
      this.damage[0] = (float)f.number("spew_damage", 15.0, 0.0, 1000.0);
      this.chargeTicks[0] = ticks(f.number("spew_charge_seconds", 0.5, 0.05, 30.0));
      this.cooldownTicks[0] = ticks(f.number("spew_cooldown_seconds", 3.0, 0.0, 600.0));
      this.spewRange = f.number("spew_range", 4.0, 1.0, 32.0);
      this.spewAngle = f.number("spew_angle", 120.0, 10.0, 360.0);
      this.cost[1] = f.integer("storm_cost", 60, 1, 1000);
      this.damage[1] = (float)f.number("storm_damage", 35.0, 0.0, 1000.0);
      this.chargeTicks[1] = ticks(f.number("storm_charge_seconds", 2.0, 0.25, 30.0));
      this.cooldownTicks[1] = ticks(f.number("storm_cooldown_seconds", 15.0, 0.0, 600.0));
      this.stormRadius = f.number("storm_radius", 6.0, 1.0, 32.0);
      this.cost[2] = f.integer("bullet_cost", 5, 1, 1000);
      this.damage[2] = (float)f.number("bullet_damage", 6.0, 0.0, 1000.0);
      this.chargeTicks[2] = ticks(f.number("bullet_charge_seconds", 0.5, 0.05, 30.0));
      this.cooldownTicks[2] = ticks(f.number("bullet_cooldown_seconds", 0.5, 0.0, 600.0));
      this.bulletRange = f.number("bullet_range", 28.0, 2.0, 128.0);
      this.bulletSpeed = f.number("bullet_speed", 2.0, 0.25, 16.0);
      this.passiveTicks = ticks(f.number("passive_seconds", 5.0, 0.0, 3600.0));
   }

   private static int ticks(double seconds) {
      return (int)Math.round(seconds * 20.0);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new PharaohSandEffect(key, Params.fields(key, applications.get(0)));
   }

   @Override
   public String flag() {
      return "pharaohs_curse";
   }

   private String sandKey(UUID id) {
      return this.key() + "/sand/" + id;
   }

   public int sand(EffectContext ctx, ServerPlayer player) {
      return (int)ctx.counter(this.sandKey(player.getUUID()));
   }

   private void setSand(EffectContext ctx, ServerPlayer player, int amount) {
      ctx.setCounter(this.sandKey(player.getUUID()), Math.max(0, Math.min(9999, amount)));
   }

   @Override
   public void onFoodEaten(EffectContext ctx, ServerPlayer player, ItemStack food) {
      if (food.is(ItemTags.SAND)) {
         this.setSand(ctx, player, this.sand(ctx, player) + 1);
         this.sync(ctx, player);
         String eaten = this.key() + "/eaten/" + player.getUUID();
         long total = ctx.counter(eaten) + 1L;
         ctx.setCounter(eaten, total);
         if (total == 512L) {
            Achievements.award(player, "sandworm");
         }
      }
   }

   @Override
   public void tick(EffectContext ctx) {
      long now = ctx.gameTime();

      for (ServerPlayer player : ctx.players()) {
         if (player.isAlive() && !player.isSpectator()) {
            PharaohSandEffect.Charge charge = this.charging.get(player.getUUID());
            if (charge != null) {
               this.tickCharge(ctx, player, charge, now);
            }

            if (this.passiveTicks > 0) {
               long due = this.nextPassive.computeIfAbsent(player.getUUID(), k -> now + this.passiveTicks);
               if (now >= due) {
                  this.nextPassive.put(player.getUUID(), now + this.passiveTicks);
                  this.setSand(ctx, player, this.sand(ctx, player) + 1);
                  this.sync(ctx, player);
               }
            }

            if (now % 20L == 0L) {
               this.penalties(ctx, player, now);
            }
         } else {
            this.endCharge(player);
         }
      }

      if (!this.bursts.isEmpty()) {
         this.tickBursts(ctx, now);
      }

      if (!this.bullets.isEmpty()) {
         this.tickBullets(ctx);
      }
   }

   @Override
   public void onClientAction(EffectContext ctx, ServerPlayer player, String action) {
      for (int ability = 0; ability < ACTIONS.length; ability++) {
         if (ACTIONS[ability].equals(action)) {
            this.start(ctx, player, ability);
         }
      }
   }

   private long[] readyTimes(UUID id) {
      return this.ready.computeIfAbsent(id, k -> new long[3]);
   }

   private void start(EffectContext ctx, ServerPlayer player, int ability) {
      UUID id = player.getUUID();
      long now = ctx.gameTime();
      if (player.isAlive() && !player.isSpectator() && !this.charging.containsKey(id) && now >= this.readyTimes(id)[ability]) {
         if (this.sand(ctx, player) < this.cost[ability]) {
            this.deny(player, now);
         } else if (player.level() instanceof ServerLevel level) {
            this.setSand(ctx, player, this.sand(ctx, player) - this.cost[ability]);
            this.charging.put(id, new PharaohSandEffect.Charge(ability, now, now + this.chargeTicks[ability]));
            lock(player, Attributes.MOVEMENT_SPEED, CHARGE_SPEED, -SLOW[ability]);
            if (ability == 1) {
               lock(player, Attributes.JUMP_STRENGTH, CHARGE_JUMP, -1.0);
               SandVisuals.pharaohSound(level, player.position());
            }

            this.sync(ctx, player);
         }
      }
   }

   private void tickCharge(EffectContext ctx, ServerPlayer player, PharaohSandEffect.Charge charge, long now) {
      if (player.level() instanceof ServerLevel level) {
         if (now < charge.end()) {
            SandVisuals.charge(level, player, (int)(now - charge.start()), this.chargeTicks[charge.ability()]);
         } else {
            this.endCharge(player);
            this.readyTimes(player.getUUID())[charge.ability()] = now + this.cooldownTicks[charge.ability()];
            switch (charge.ability()) {
               case 0:
                  this.spew(ctx, level, player, now);
                  break;
               case 1:
                  this.explode(level, player);
                  break;
               default:
                  this.shoot(level, player);
            }

            this.sync(ctx, player);
         }
      }
   }

   private void spew(EffectContext ctx, ServerLevel level, ServerPlayer player, long now) {
      Vec3 mouth = SandVisuals.mouth(player);
      Vec3 look = player.getLookAngle();
      SandVisuals.spewStart(level, player, mouth, look);
      this.coneDamage(level, player, mouth, look);
      this.bursts.add(new PharaohSandEffect.Burst(player.getUUID(), now, mouth, look));
      this.tickBursts(ctx, now);
   }

   private void tickBursts(EffectContext ctx, long now) {
      for (int i = this.bursts.size() - 1; i >= 0; i--) {
         PharaohSandEffect.Burst burst = this.bursts.get(i);
         int step = (int)(now - burst.start());
         ServerPlayer player = ctx.server().getPlayerList().getPlayer(burst.player());
         if (step < 5 && player != null && player.level() instanceof ServerLevel level) {
            SandVisuals.spewShell(level, burst.mouth(), burst.look(), this.spewAngle, this.spewRange * (step + 1) / 5.0, step == 4);
         } else {
            this.bursts.remove(i);
         }
      }
   }

   private void coneDamage(ServerLevel level, ServerPlayer player, Vec3 mouth, Vec3 look) {
      double halfAngle = Math.toRadians(this.spewAngle / 2.0);
      DamageSource source = level.damageSources().indirectMagic(player, player);

      for (LivingEntity target : level.getEntitiesOfClass(
         LivingEntity.class, new AABB(mouth, mouth).inflate(this.spewRange + 2.0), e -> e != player && e.isAlive() && !e.isSpectator()
      )) {
         Vec3 center = target.getBoundingBox().getCenter();
         Vec3 to = center.subtract(mouth);
         double distance = to.length();
         if (!(distance > this.spewRange + target.getBbWidth() / 2.0F)) {
            if (distance > 0.001) {
               double angle = Math.acos(Math.max(-1.0, Math.min(1.0, to.dot(look) / distance)));
               if (angle - Math.atan2(target.getBbWidth() / 2.0F, distance) > halfAngle) {
                  continue;
               }
            }

            if (level.clip(new ClipContext(mouth, center, Block.COLLIDER, Fluid.NONE, player)).getType() == Type.MISS) {
               target.hurtServer(level, source, this.damage[0]);
               SandVisuals.push(target, player.position(), 0.5);
            }
         }
      }
   }

   private void explode(ServerLevel level, ServerPlayer player) {
      Vec3 center = player.position();
      SandVisuals.storm(level, center, this.stormRadius, true);
      DamageSource source = level.damageSources().indirectMagic(player, player);

      for (LivingEntity target : level.getEntitiesOfClass(
         LivingEntity.class, player.getBoundingBox().inflate(this.stormRadius), e -> e != player && e.isAlive() && !e.isSpectator()
      )) {
         if (!(target.getBoundingBox().distanceToSqr(center) > this.stormRadius * this.stormRadius)) {
            target.hurtServer(level, source, this.damage[1]);
            if (target.isAlive()) {
               SandVisuals.launch(target, center, 1.6, 0.25);
            }
         }
      }
   }

   private void shoot(ServerLevel level, ServerPlayer player) {
      Vec3 look = player.getLookAngle();
      this.bullets.add(new PharaohSandEffect.Bullet(player.getUUID(), player.getEyePosition().add(look.scale(0.4)), look, this.bulletRange));
      SandVisuals.bulletFired(level, player);
   }

   private void tickBullets(EffectContext ctx) {
      for (int i = this.bullets.size() - 1; i >= 0; i--) {
         PharaohSandEffect.Bullet bullet = this.bullets.get(i);
         ServerPlayer owner = ctx.server().getPlayerList().getPlayer(bullet.owner);
         if (owner != null && owner.isAlive() && owner.level() instanceof ServerLevel level) {
            double var13 = Math.min(this.bulletSpeed, bullet.left);
            Vec3 from = bullet.pos;
            Vec3 to = from.add(bullet.dir.scale(var13));
            BlockHitResult wall = level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, owner));
            Vec3 stop = wall.getType() == Type.MISS ? to : wall.getLocation();
            EntityHitResult hit = ProjectileUtil.getEntityHitResult(
               level,
               owner,
               from,
               stop,
               new AABB(from, stop).inflate(1.0),
               e -> e instanceof LivingEntity living && living.isAlive() && !living.isSpectator(),
               0.15F
            );
            if (hit != null) {
               SandVisuals.bulletStep(level, from, hit.getLocation());
               SandVisuals.bulletImpact(level, hit.getLocation(), true);
               hit.getEntity().hurtServer(level, level.damageSources().playerAttack(owner), this.damage[2]);
               SandVisuals.push(hit.getEntity(), owner.position(), 0.2);
               this.bullets.remove(i);
            } else {
               SandVisuals.bulletStep(level, from, stop);
               bullet.pos = stop;
               bullet.left -= var13;
               if (wall.getType() != Type.MISS || bullet.left <= 1.0E-6) {
                  SandVisuals.bulletImpact(level, stop, false);
                  this.bullets.remove(i);
               }
            }
         } else {
            this.bullets.remove(i);
         }
      }
   }

   private void endCharge(ServerPlayer player) {
      if (this.charging.remove(player.getUUID()) != null) {
         unlock(player);
      }
   }

   private static void lock(ServerPlayer player, Holder<Attribute> attribute, Identifier id, double amount) {
      AttributeInstance instance = player.getAttribute(attribute);
      if (instance != null) {
         instance.removeModifier(id);
         instance.addTransientModifier(new AttributeModifier(id, amount, Operation.ADD_MULTIPLIED_TOTAL));
      }
   }

   private static void unlock(ServerPlayer player) {
      for (Holder<Attribute> attribute : List.of(Attributes.MOVEMENT_SPEED, Attributes.JUMP_STRENGTH)) {
         AttributeInstance instance = player.getAttribute(attribute);
         if (instance != null) {
            instance.removeModifier(CHARGE_SPEED);
            instance.removeModifier(CHARGE_JUMP);
         }
      }
   }

   private void deny(ServerPlayer player, long now) {
      if (now - this.lastDenied.getOrDefault(player.getUUID(), -100L) >= 20L) {
         this.lastDenied.put(player.getUUID(), now);
         player.sendSystemMessage(Component.translatable("wildcards.pharaoh.no_sand").withStyle(ChatFormatting.RED));
      }
   }

   private void penalties(EffectContext ctx, ServerPlayer player, long now) {
      int sand = this.sand(ctx, player);
      UUID id = player.getUUID();
      if (sand > 100) {
         player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1, true, false, true));
         player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 200, 0, true, false, true));
      } else if (sand > 50) {
         player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 0, true, false, true));
      }

      if (sand >= 150 && !player.isCreative() && player.level() instanceof ServerLevel level) {
         long since = this.overSince.computeIfAbsent(id, k -> now);
         long held = now - since;
         float amount = held < 150L ? 1.0F : (held < 300L ? 2.0F : 3.0F);
         player.hurtServer(level, StillDamageEffect.trueDamage(level), amount);
      } else {
         this.overSince.remove(id);
      }
   }

   @Override
   public void onDeath(EffectContext ctx, LivingEntity entity, DamageSource source) {
      if (entity instanceof ServerPlayer player && player.level() instanceof ServerLevel level) {
         this.endCharge(player);
         int var8 = this.sand(ctx, player);
         this.setSand(ctx, player, 0);
         this.overSince.remove(player.getUUID());
         if (var8 > 0) {
            SandVisuals.storm(level, player.position(), 3.5, false);

            for (int left = var8; left > 0; left -= 64) {
               player.spawnAtLocation(level, new ItemStack(Items.SAND, Math.min(64, left)));
            }
         }
      }
   }

   private void sync(EffectContext ctx, ServerPlayer player) {
      long now = ctx.gameTime();
      UUID id = player.getUUID();
      long[] readyAt = this.readyTimes(id);
      int[] left = new int[3];

      for (int i = 0; i < 3; i++) {
         left[i] = (int)Math.max(0L, readyAt[i] - now);
      }

      PharaohSandEffect.Charge charge = this.charging.get(id);
      int activeAbility = charge == null ? -1 : charge.ability();
      int chargeLeft = charge == null ? 0 : (int)Math.max(0L, charge.end() - now);
      int chargeTotal = charge == null ? 0 : this.chargeTicks[charge.ability()];
      send(
         player,
         new SandStatePayload(
            true, this.sand(ctx, player), (int[])this.cost.clone(), left, (int[])this.cooldownTicks.clone(), activeAbility, chargeLeft, chargeTotal
         )
      );
   }

   private static void send(ServerPlayer player, SandStatePayload payload) {
      if (ServerPlayNetworking.canSend(player, SandStatePayload.TYPE)) {
         ServerPlayNetworking.send(player, payload);
      }
   }

   @Override
   public void applyToPlayer(EffectContext ctx, ServerPlayer player) {
      this.sync(ctx, player);
   }

   @Override
   public void removeFromPlayer(EffectContext ctx, ServerPlayer player) {
      this.endCharge(player);
      UUID id = player.getUUID();
      this.ready.remove(id);
      this.overSince.remove(id);
      this.nextPassive.remove(id);
      this.bullets.removeIf(b -> b.owner.equals(id));
      send(player, SandStatePayload.OFF);
   }

   @Override
   public List<String> describeArgs() {
      return List.of(Fmt.num(this.passiveTicks / 20.0), Fmt.num(this.cost[0]), Fmt.num(this.cost[1]), Fmt.num(this.cost[2]));
   }

   private static final class Bullet {
      final UUID owner;
      Vec3 pos;
      final Vec3 dir;
      double left;

      Bullet(UUID owner, Vec3 pos, Vec3 dir, double left) {
         this.owner = owner;
         this.pos = pos;
         this.dir = dir;
         this.left = left;
      }
   }

   private record Burst(UUID player, long start, Vec3 mouth, Vec3 look) {
   }

   private record Charge(int ability, long start, long end) {
   }
}
