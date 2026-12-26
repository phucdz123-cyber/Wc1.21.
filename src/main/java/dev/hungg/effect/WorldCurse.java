/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents
 *  net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
 *  net.minecraft.ChatFormatting
 *  net.minecraft.core.Holder
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket
 *  net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket
 *  net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket
 *  net.minecraft.network.protocol.game.ClientboundSoundPacket
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.MinecraftServer
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.util.RandomSource
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.ai.attributes.AttributeInstance
 *  net.minecraft.world.entity.ai.attributes.AttributeModifier
 *  net.minecraft.world.entity.ai.attributes.AttributeModifier$Operation
 *  net.minecraft.world.entity.ai.attributes.Attributes
 *  net.minecraft.world.entity.boss.enderdragon.EnderDragon
 *  net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.entity.EntityTypeTest
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect;

import dev.hungg.Wildcards;
import dev.hungg.trigger.Triggers;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.level.Level;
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
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (Triggers.current() == null) {
                return;
            }
            if (entity instanceof Mob) {
                Mob mob = (Mob)entity;
                try {
                    WorldCurse.applyHealth(mob, WorldCurse.hpBonus(WorldCurse.milestones()));
                }
                catch (RuntimeException e) {
                    Wildcards.LOGGER.warn("Could not apply the Wildcards curse to {}: {}", (Object)entity.getType(), (Object)e.toString());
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
        return WorldCurse.milestones().contains("enter_end");
    }

    public static float modifyDamage(LivingEntity victim, DamageSource source, float amount) {
        if (amount <= 0.0f) {
            return amount;
        }
        Set<String> milestones = WorldCurse.milestones();
        if (milestones.isEmpty()) {
            return amount;
        }
        float result = amount;
        double bonus = WorldCurse.damageBonus(milestones);
        if (bonus > 0.0 && victim instanceof ServerPlayer && source.getEntity() instanceof Mob) {
            result *= (float)(1.0 + bonus);
        }
        if (victim instanceof EnderDragon && milestones.contains("enter_end") && (double)victim.getHealth() < (double)victim.getMaxHealth() * 0.5) {
            result *= 0.75f;
        }
        return result;
    }

    public static boolean strafeMore(RandomSource random) {
        return WorldCurse.endCurse() && random.nextDouble() < 0.4;
    }

    public static void perchShot(ServerLevel level, EnderDragon dragon, int shot) {
        List<ServerPlayer> targets;
        if (!WorldCurse.endCurse()) {
            return;
        }
        if (shot == 0) {
            level.playSound(null, dragon.getX(), dragon.getY(), dragon.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 5.0f, 2.0f);
        }
        if ((targets = level.players().stream().filter(p -> p.isAlive() && !p.isSpectator() && !p.isCreative() && p.distanceToSqr((Entity)dragon) <= 4096.0).sorted(Comparator.comparingDouble(p -> p.distanceToSqr((Entity)dragon))).toList()).isEmpty()) {
            return;
        }
        ServerPlayer target = targets.get(shot % targets.size());
        Vec3 view = dragon.getViewVector(1.0f);
        double x = dragon.head.getX() - view.x;
        double y = dragon.head.getY(0.5) + 0.5;
        double z = dragon.head.getZ() - view.z;
        Vec3 direction = new Vec3(target.getX() - x, target.getY(0.5) - y, target.getZ() - z).normalize();
        DragonFireball ball = new DragonFireball((Level)level, (LivingEntity)dragon, direction);
        ball.snapTo(x, y, z, 0.0f, 0.0f);
        level.addFreshEntity((Entity)ball);
    }

    public static void onMilestone(MinecraftServer server, String id) {
        boolean nether = id.equals("enter_nether");
        if (!nether && !id.equals("enter_end")) {
            return;
        }
        WorldCurse.refresh(server);
        WorldCurse.announce(server, nether);
    }

    public static void refresh(MinecraftServer server) {
        if (Triggers.current() == null) {
            return;
        }
        double hp = WorldCurse.hpBonus(WorldCurse.milestones());
        for (ServerLevel level : server.getAllLevels()) {
            for (Mob mob : new ArrayList(level.getEntities(EntityTypeTest.forClass(Mob.class), e -> true))) {
                try {
                    WorldCurse.applyHealth(mob, hp);
                }
                catch (RuntimeException e2) {
                    Wildcards.LOGGER.warn("Could not apply the Wildcards curse to {}: {}", (Object)mob.getType(), (Object)e2.toString());
                }
            }
        }
    }

    private static void applyHealth(Mob mob, double bonus) {
        AttributeInstance max = mob.getAttribute(Attributes.MAX_HEALTH);
        if (max == null) {
            return;
        }
        AttributeModifier current = max.getModifier(HP_ID);
        if (bonus <= 0.0) {
            if (current == null) {
                return;
            }
            max.removeModifier(HP_ID);
            if (mob.getHealth() > mob.getMaxHealth()) {
                mob.setHealth(mob.getMaxHealth());
            }
            return;
        }
        if (current != null && current.amount() == bonus) {
            return;
        }
        float before = mob.getMaxHealth();
        max.addOrReplacePermanentModifier(new AttributeModifier(HP_ID, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        float gained = mob.getMaxHealth() - before;
        if (gained > 0.0f) {
            mob.heal(gained);
        }
    }

    private static MutableComponent red(String text) {
        return Component.literal((String)text).withStyle(ChatFormatting.RED);
    }

    private static String percent(double value) {
        return "+" + Math.round(value * 100.0) + "%";
    }

    private static MutableComponent line(MutableComponent text) {
        return Component.literal((String)"\u00bb ").withStyle(ChatFormatting.RED).append((Component)text.withStyle(ChatFormatting.YELLOW));
    }

    private static void announce(MinecraftServer server, boolean nether) {
        double hp = nether ? 0.25 : 0.5;
        double damage = nether ? 0.15 : 0.3;
        MutableComponent title = Component.translatable((String)"wildcards.curse.title").withStyle(new ChatFormatting[]{ChatFormatting.RED, ChatFormatting.BOLD});
        MutableComponent dragonName = Component.translatable((String)"wildcards.curse.dragon_name").withStyle(new ChatFormatting[]{ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD});
        server.getPlayerList().broadcastSystemMessage((Component)title.copy(), false);
        server.getPlayerList().broadcastSystemMessage((Component)WorldCurse.line(Component.translatable((String)"wildcards.curse.stats", (Object[])new Object[]{WorldCurse.red(WorldCurse.percent(hp) + " HP"), WorldCurse.red(WorldCurse.percent(damage))})), false);
        if (!nether) {
            server.getPlayerList().broadcastSystemMessage((Component)WorldCurse.line(Component.translatable((String)"wildcards.curse.dragon", (Object[])new Object[]{dragonName, WorldCurse.red("-" + Math.round(25.0) + "%"), WorldCurse.red(Math.round(50.0) + "% HP")})), false);
            server.getPlayerList().broadcastSystemMessage((Component)WorldCurse.line(Component.translatable((String)"wildcards.curse.perch", (Object[])new Object[]{dragonName})), false);
        }
        Holder sound = Holder.direct((Object)SoundEvents.ELDER_GUARDIAN_CURSE);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            player.connection.send((Packet)new ClientboundSetTitlesAnimationPacket(10, 60, 20));
            player.connection.send((Packet)new ClientboundSetSubtitleTextPacket((Component)Component.empty()));
            player.connection.send((Packet)new ClientboundSetTitleTextPacket((Component)title));
            player.connection.send((Packet)new ClientboundSoundPacket(sound, SoundSource.MASTER, player.getX(), player.getY(), player.getZ(), 1.0f, 0.5f, player.getRandom().nextLong()));
        }
    }
}

