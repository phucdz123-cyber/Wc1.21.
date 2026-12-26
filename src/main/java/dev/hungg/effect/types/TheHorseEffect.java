/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.ChatFormatting
 *  net.minecraft.core.Holder
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.protocol.Packet
 *  net.minecraft.network.protocol.game.ClientboundSoundPacket
 *  net.minecraft.resources.Identifier
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 *  net.minecraft.world.damagesource.DamageSource
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EntitySpawnReason
 *  net.minecraft.world.entity.EntityTypes
 *  net.minecraft.world.entity.EquipmentSlot
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.ai.attributes.Attributes
 *  net.minecraft.world.entity.ai.goal.FloatGoal
 *  net.minecraft.world.entity.ai.goal.Goal
 *  net.minecraft.world.entity.ai.goal.GoalSelector
 *  net.minecraft.world.entity.ai.goal.LookAtPlayerGoal
 *  net.minecraft.world.entity.animal.equine.Horse
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.Items
 *  net.minecraft.world.level.ItemLike
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.level.entity.EntityTypeTest
 *  net.minecraft.world.level.storage.loot.LootContext
 *  net.minecraft.world.level.storage.loot.parameters.LootContextParams
 *  net.minecraft.world.phys.AABB
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.Wildcards;
import dev.hungg.achievement.Achievements;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.HorseFollowGoal;
import dev.hungg.mixin.MobAccessor;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.animal.equine.Horse;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;

public final class TheHorseEffect
extends Effect
implements Hooks.Ticking,
Hooks.Death,
Hooks.Loot,
Hooks.EntityLoad {
    private static final String TAG = "wildcards_the_horse";
    private static final String TARGET_TAG = "wildcards_horse_target:";
    private static final int RESPAWN_TICKS = 600;
    private static final int LOST_SECONDS = 10;
    private static final double TELEPORT_DISTANCE_SQ = 400.0;
    private static final double SOUND_RANGE_SQ = 2304.0;
    private static final int SOUND_LAYERS = 2;
    private static final long RIDE_TICKS = 3140L;
    private static final double BLOCKS_PER_SECOND = 43.17;
    private final String hiKey;
    private final String loKey;
    private final String respawnKey;
    private int lostSeconds;
    private final Map<UUID, Long> rides = new HashMap<UUID, Long>();

    private TheHorseEffect(String key) {
        super(key);
        this.hiKey = key + "/hi";
        this.loKey = key + "/lo";
        this.respawnKey = key + "/respawn";
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new TheHorseEffect(key);
    }

    public static boolean isTheHorse(Entity entity) {
        return entity != null && entity.entityTags().contains(TAG);
    }

    private UUID horseId(EffectContext ctx) {
        long hi = ctx.counter(this.hiKey);
        long lo = ctx.counter(this.loKey);
        return hi == 0L && lo == 0L ? null : new UUID(hi, lo);
    }

    private void setHorseId(EffectContext ctx, UUID id) {
        ctx.setCounter(this.hiKey, id == null ? 0L : id.getMostSignificantBits());
        ctx.setCounter(this.loKey, id == null ? 0L : id.getLeastSignificantBits());
    }

    private Horse find(EffectContext ctx) {
        UUID id = this.horseId(ctx);
        if (id == null) {
            return null;
        }
        for (ServerLevel level : ctx.server().getAllLevels()) {
            Horse horse;
            Entity entity = level.getEntity(id);
            if (!(entity instanceof Horse) || !(horse = (Horse)entity).isAlive()) continue;
            return horse;
        }
        return null;
    }

    static ServerPlayer targetOf(Mob mob) {
        Level level = mob.level();
        if (!(level instanceof ServerLevel)) {
            return null;
        }
        ServerLevel level2 = (ServerLevel)level;
        for (String tag : mob.entityTags()) {
            if (!tag.startsWith(TARGET_TAG)) continue;
            try {
                ServerPlayer player = level2.getServer().getPlayerList().getPlayer(UUID.fromString(tag.substring(TARGET_TAG.length())));
                return player != null && player.isAlive() && !player.isSpectator() ? player : null;
            }
            catch (IllegalArgumentException e) {
                return null;
            }
        }
        return null;
    }

    private static void setTarget(Horse horse, ServerPlayer player) {
        for (String tag : List.copyOf(horse.entityTags())) {
            if (!tag.startsWith(TARGET_TAG)) continue;
            horse.removeTag(tag);
        }
        horse.addTag(TARGET_TAG + String.valueOf(player.getUUID()));
    }

    private static ServerPlayer randomPlayer(EffectContext ctx) {
        ArrayList<ServerPlayer> players = new ArrayList<ServerPlayer>();
        for (ServerPlayer p : ctx.players()) {
            if (!p.isAlive() || p.isSpectator() || p.connection == null || !p.connection.hasClientLoaded() || !p.level().isPositionEntityTicking(p.blockPosition())) continue;
            players.add(p);
        }
        return players.isEmpty() ? null : (ServerPlayer)players.get(ThreadLocalRandom.current().nextInt(players.size()));
    }

    @Override
    public void tick(EffectContext ctx) {
        long now = ctx.gameTime();
        if (now % 20L != 0L) {
            return;
        }
        Horse horse = this.find(ctx);
        if (horse == null) {
            this.rides.clear();
            if (this.horseId(ctx) != null && ++this.lostSeconds < 10) {
                return;
            }
            this.lostSeconds = 0;
            this.setHorseId(ctx, null);
            if (ctx.counter(this.respawnKey) <= now) {
                this.spawn(ctx);
            }
            return;
        }
        this.lostSeconds = 0;
        this.trackRider(horse, now);
        ServerPlayer target = TheHorseEffect.targetOf((Mob)horse);
        if (target == null) {
            target = TheHorseEffect.randomPlayer(ctx);
            if (target == null) {
                return;
            }
            TheHorseEffect.setTarget(horse, target);
        }
        if (horse.level() != target.level()) {
            horse.discard();
            this.setHorseId(ctx, null);
            this.spawn(ctx);
            return;
        }
        if (!TheHorseEffect.hasOurGoals(horse)) {
            TheHorseEffect.dress(horse);
        }
        if (!horse.isVehicle() && horse.distanceToSqr((Entity)target) > 400.0) {
            TheHorseEffect.placeNear(horse, target);
        }
        if (now % 60L == 0L) {
            TheHorseEffect.randomizeSpeed(horse);
        }
        TheHorseEffect.makeNoise(horse);
    }

    private void trackRider(Horse horse, long now) {
        ServerPlayer p;
        Entity entity = horse.getFirstPassenger();
        ServerPlayer rider = entity instanceof ServerPlayer ? (p = (ServerPlayer)entity) : null;
        this.rides.keySet().removeIf(id -> rider == null || !id.equals(rider.getUUID()));
        if (rider == null) {
            return;
        }
        long start = this.rides.computeIfAbsent(rider.getUUID(), id -> now);
        if (now - start >= 3140L) {
            Achievements.award(rider, "old_town_road");
        }
    }

    @Override
    public void onDeath(EffectContext ctx, LivingEntity entity, DamageSource source) {
        Horse horse;
        if (!(entity instanceof Horse && (horse = (Horse)entity).entityTags().contains(TAG) && horse.getUUID().equals(this.horseId(ctx)))) {
            return;
        }
        this.setHorseId(ctx, null);
        ctx.setCounter(this.respawnKey, ctx.gameTime() + 600L);
    }

    @Override
    public void onEntityLoad(EffectContext ctx, Entity entity) {
        Horse horse;
        if (entity instanceof Horse && (horse = (Horse)entity).entityTags().contains(TAG) && !horse.getUUID().equals(this.horseId(ctx))) {
            horse.discard();
        }
    }

    @Override
    public void modifyDrops(EffectContext ctx, LootContext loot, List<ItemStack> drops) {
        if (TheHorseEffect.isTheHorse((Entity)loot.getOptional(LootContextParams.THIS_ENTITY))) {
            drops.clear();
        }
    }

    @Override
    public void remove(EffectContext ctx) {
        for (ServerLevel level : ctx.server().getAllLevels()) {
            for (Horse horse : level.getEntities((EntityTypeTest)EntityTypes.HORSE, TheHorseEffect::isTheHorse)) {
                horse.discard();
            }
        }
        this.setHorseId(ctx, null);
        ctx.setCounter(this.respawnKey, 0L);
    }

    private void spawn(EffectContext ctx) {
        ServerPlayer target = TheHorseEffect.randomPlayer(ctx);
        if (target == null) {
            return;
        }
        ServerLevel level = target.level();
        Horse horse = (Horse)EntityTypes.HORSE.create((Level)level, EntitySpawnReason.EVENT);
        if (horse == null) {
            return;
        }
        horse.addTag(TAG);
        TheHorseEffect.setTarget(horse, target);
        TheHorseEffect.placeNear(horse, target);
        TheHorseEffect.dress(horse);
        horse.setHealth(100.0f);
        TheHorseEffect.randomizeSpeed(horse);
        this.setHorseId(ctx, horse.getUUID());
        ctx.setCounter(this.respawnKey, 0L);
        if (!level.addFreshEntity((Entity)horse)) {
            this.setHorseId(ctx, null);
            return;
        }
        TheHorseEffect.playSound(horse, (Holder<SoundEvent>)Holder.direct((Object)SoundEvent.createVariableRangeEvent((Identifier)Wildcards.id("vine_boom"))));
    }

    private static void dress(Horse horse) {
        horse.setCustomName((Component)Component.literal((String)"The Horse").withStyle(new ChatFormatting[]{ChatFormatting.GOLD, ChatFormatting.BOLD}));
        horse.setCustomNameVisible(true);
        horse.setPersistenceRequired();
        horse.setTamed(true);
        horse.setItemSlot(EquipmentSlot.SADDLE, new ItemStack((ItemLike)Items.SADDLE));
        horse.setDropChance(EquipmentSlot.SADDLE, 0.0f);
        horse.skipDropExperience();
        horse.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100.0);
        horse.getAttribute(Attributes.JUMP_STRENGTH).setBaseValue(0.7);
        GoalSelector goals = ((MobAccessor)horse).wildcards$goalSelector();
        goals.removeAllGoals(goal -> true);
        goals.addGoal(0, (Goal)new FloatGoal((Mob)horse));
        goals.addGoal(1, (Goal)new HorseFollowGoal((Mob)horse));
        goals.addGoal(2, (Goal)new LookAtPlayerGoal((Mob)horse, ServerPlayer.class, 8.0f));
    }

    private static boolean hasOurGoals(Horse horse) {
        return ((MobAccessor)horse).wildcards$goalSelector().getAvailableGoals().stream().anyMatch(g -> g.getGoal() instanceof HorseFollowGoal);
    }

    private static void placeNear(Horse horse, ServerPlayer target) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        ServerLevel level = target.level();
        horse.snapTo(target.getX(), target.getY(), target.getZ(), random.nextFloat() * 360.0f, 0.0f);
        AABB home = horse.getBoundingBox();
        for (int attempt = 0; attempt < 20; ++attempt) {
            double dy;
            double angle = random.nextDouble() * Math.PI * 2.0;
            double dist = 2.0 + random.nextDouble();
            double dx = Math.cos(angle) * dist;
            double dz = Math.sin(angle) * dist;
            double d = dy = attempt < 10 ? 0.0 : 1.0;
            if (!level.noCollision((Entity)horse, home.move(dx, dy, dz))) continue;
            horse.snapTo(target.getX() + dx, target.getY() + dy, target.getZ() + dz, horse.getYRot(), 0.0f);
            break;
        }
        horse.getNavigation().stop();
    }

    private static void randomizeSpeed(Horse horse) {
        double blocksPerSecond = 2.0 + ThreadLocalRandom.current().nextDouble() * 18.0;
        horse.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(blocksPerSecond / 43.17);
    }

    private static void makeNoise(Horse horse) {
        Object sound;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double roll = random.nextDouble();
        if (roll < 0.9) {
            SoundEvent[] horseSounds = new SoundEvent[]{SoundEvents.HORSE_AMBIENT, SoundEvents.HORSE_HURT, SoundEvents.HORSE_DEATH, SoundEvents.HORSE_ANGRY};
            sound = Holder.direct((Object)horseSounds[random.nextInt(horseSounds.length)]);
        } else {
            sound = roll < 0.95 ? SoundEvents.AMBIENT_CAVE : Holder.direct((Object)SoundEvent.createVariableRangeEvent((Identifier)Wildcards.id("vine_boom")));
        }
        TheHorseEffect.playSound(horse, (Holder<SoundEvent>)sound);
    }

    private static void playSound(Horse horse, Holder<SoundEvent> sound) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        float pitch = 0.5f + random.nextFloat() * 1.5f;
        for (ServerPlayer player : ((ServerLevel)horse.level()).players()) {
            if (player.distanceToSqr((Entity)horse) > 2304.0) continue;
            for (int layer = 0; layer < 2; ++layer) {
                player.connection.send((Packet)new ClientboundSoundPacket(sound, SoundSource.NEUTRAL, horse.getX(), horse.getY(), horse.getZ(), 1.0f, pitch, random.nextLong()));
            }
        }
    }
}

