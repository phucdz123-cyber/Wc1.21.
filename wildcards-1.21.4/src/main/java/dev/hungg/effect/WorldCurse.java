package dev.hungg.effect;

import dev.hungg.Wildcards;
import dev.hungg.trigger.Triggers;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.Load;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;

public final class WorldCurse {
   public static final double NETHER_HP = 0.25;
   public static final double END_HP = 0.5;
   public static final double NETHER_DAMAGE = 0.15;
   public static final double END_DAMAGE = 0.3;
   public static final double DRAGON_REDUCTION = 0.25;
   public static final double DRAGON_LOW_HP = 0.5;
   public static final double EXTRA_STRAFE_CHANCE = 0.4;
   public static final int PERCH_SHOTS = 5;
   public static final int PERCH_SHOT_GAP_TICKS = 4;
   public static final double PERCH_RANGE = 64.0;
   private static final Identifier HP_ID = Wildcards.id("curse/max_health");

   private WorldCurse() {
   }

   public static void register() {
      ServerLifecycleEvents.SERVER_STARTED.register(WorldCurse::refresh);
      ServerEntityEvents.ENTITY_LOAD.register((Load)(entity, level) -> {
         if (Triggers.current() != null) {
            if (entity instanceof Mob mob) {
               try {
                  applyHealth(mob, hpBonus(milestones()));
               } catch (RuntimeException e) {
                  Wildcards.LOGGER.warn("Could not apply the Wildcards curse to {}: {}", entity.getType(), e.toString());
               }
            }
         }
      });
   }

   public static double hpBonus(Set<String> milestones) {
      return (milestones.contains("enter_nether") ? 0.25 : 0.0) + (milestones.contains("enter_end") ? 0.5 : 0.0);
   }

   public static double damageBonus(Set<String> milestones) {
      return (milestones.contains("enter_nether") ? 0.15 : 0.0) + (milestones.contains("enter_end") ? 0.3 : 0.0);
   }

   private static Set<String> milestones() {
      Triggers t = Triggers.current();
      return t == null ? Set.of() : t.engine().run().milestones();
   }

   public static boolean endCurse() {
      return milestones().contains("enter_end");
   }

   public static float modifyDamage(LivingEntity victim, DamageSource source, float amount) {
      if (amount <= 0.0F) {
         return amount;
      }

      Set<String> milestones = milestones();
      if (milestones.isEmpty()) {
         return amount;
      }

      float result = amount;
      double bonus = damageBonus(milestones);
      if (bonus > 0.0 && victim instanceof ServerPlayer && source.getEntity() instanceof Mob) {
         result *= (float)(1.0 + bonus);
      }

      if (victim instanceof EnderDragon && milestones.contains("enter_end") && victim.getHealth() < victim.getMaxHealth() * 0.5) {
         result *= 0.75F;
      }

      return result;
   }

   public static boolean strafeMore(RandomSource random) {
      return endCurse() && random.nextDouble() < 0.4;
   }

   public static void perchShot(ServerLevel level, EnderDragon dragon, int shot) {
      if (endCurse()) {
         if (shot == 0) {
            level.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 5.0F, 2.0F);
         }

         List<ServerPlayer> targets = level.players()
            .stream()
            .filter(p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceToSqr(dragon) <= 4096.0)
            .sorted(Comparator.comparingDouble(p -> p.distanceToSqr(dragon)))
            .toList();
         if (!targets.isEmpty()) {
            ServerPlayer target = targets.get(shot % targets.size());
            Vec3 view = dragon.getViewVector(1.0F);
            double x = dragon.head.getX() - view.x;
            double y = dragon.head.getY(0.5) + 0.5;
            double z = dragon.head.getZ() - view.z;
            Vec3 direction = new Vec3(target.getX() - x, target.getY(0.5) - y, target.getZ() - z).normalize();
            DragonFireball ball = new DragonFireball(level, dragon, direction);
            ball.snapTo(x, y, z, 0.0F, 0.0F);
            level.addFreshEntity(ball);
         }
      }
   }

   public static void onMilestone(MinecraftServer server, String id) {
      boolean nether = id.equals("enter_nether");
      if (nether || id.equals("enter_end")) {
         refresh(server);
         announce(server, nether);
      }
   }

   public static void refresh(MinecraftServer server) {
      if (Triggers.current() != null) {
         double hp = hpBonus(milestones());

         for (ServerLevel level : server.getAllLevels()) {
            for (Mob mob : new ArrayList(level.getEntities(EntityTypeTest.forClass(Mob.class), e -> true))) {
               try {
                  applyHealth(mob, hp);
               } catch (RuntimeException e) {
                  Wildcards.LOGGER.warn("Could not apply the Wildcards curse to {}: {}", mob.getType(), e.toString());
               }
            }
         }
      }
   }

   private static void applyHealth(Mob mob, double bonus) {
      AttributeInstance max = mob.getAttribute(Attributes.MAX_HEALTH);
      if (max != null) {
         AttributeModifier current = max.getModifier(HP_ID);
         if (bonus <= 0.0) {
            if (current != null) {
               max.removeModifier(HP_ID);
               if (mob.getHealth() > mob.getMaxHealth()) {
                  mob.setHealth(mob.getMaxHealth());
               }
            }
         } else if (current == null || current.amount() != bonus) {
            float before = mob.getMaxHealth();
            max.addOrReplacePermanentModifier(new AttributeModifier(HP_ID, bonus, Operation.ADD_MULTIPLIED_BASE));
            float gained = mob.getMaxHealth() - before;
            if (gained > 0.0F) {
               mob.heal(gained);
            }
         }
      }
   }

   private static MutableComponent red(String text) {
      return Component.literal(text).withStyle(ChatFormatting.RED);
   }

   private static String percent(double value) {
      return "+" + Math.round(value * 100.0) + "%";
   }

   private static MutableComponent line(MutableComponent text) {
      return Component.literal("» ").withStyle(ChatFormatting.RED).append(text.withStyle(ChatFormatting.YELLOW));
   }

   private static void announce(MinecraftServer server, boolean nether) {
      double hp = nether ? 0.25 : 0.5;
      double damage = nether ? 0.15 : 0.3;
      MutableComponent title = Component.translatable("wildcards.curse.title").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD});
      MutableComponent dragonName = Component.translatable("wildcards.curse.dragon_name")
         .withStyle(new ChatFormatting[]{ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD});
      server.getPlayerList().broadcastSystemMessage(title.copy(), false);
      server.getPlayerList()
         .broadcastSystemMessage(line(Component.translatable("wildcards.curse.stats", new Object[]{red(percent(hp) + " HP"), red(percent(damage))})), false);
      if (!nether) {
         server.getPlayerList()
            .broadcastSystemMessage(
               line(
                  Component.translatable("wildcards.curse.dragon", new Object[]{dragonName, red("-" + Math.round(25.0) + "%"), red(Math.round(50.0) + "% HP")})
               ),
               false
            );
         server.getPlayerList().broadcastSystemMessage(line(Component.translatable("wildcards.curse.perch", new Object[]{dragonName})), false);
      }

      Holder<SoundEvent> sound = Holder.direct(SoundEvents.ELDER_GUARDIAN_CURSE);

      for (ServerPlayer player : server.getPlayerList().getPlayers()) {
         player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
         player.connection.send(new ClientboundSetSubtitleTextPacket(Component.empty()));
         player.connection.send(new ClientboundSetTitleTextPacket(title));
         player.connection
            .send(new ClientboundSoundPacket(sound, SoundSource.MASTER, player.getX(), player.getY(), player.getZ(), 1.0F, 0.5F, player.getRandom().nextLong()));
      }
   }
}
