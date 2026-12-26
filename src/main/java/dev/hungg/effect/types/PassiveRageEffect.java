/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.core.particles.ParticleOptions
 *  net.minecraft.core.particles.ParticleTypes
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.EntitySelector
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.NeutralMob
 *  net.minecraft.world.entity.ai.goal.Goal
 *  net.minecraft.world.entity.ai.goal.Goal$Flag
 *  net.minecraft.world.entity.ai.goal.GoalSelector
 *  net.minecraft.world.entity.ai.goal.WrappedGoal
 *  net.minecraft.world.entity.animal.Animal
 *  net.minecraft.world.entity.monster.Enemy
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.level.Level
 */
package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import dev.hungg.effect.types.Params;
import dev.hungg.effect.types.TheHorseEffect;
import dev.hungg.mixin.MobAccessor;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class PassiveRageEffect
extends Effect
implements Hooks.EntityLoad {
    private final double chance;
    private final float damage;

    private PassiveRageEffect(String key, double chance, float damage) {
        super(key);
        this.chance = chance;
        this.damage = damage;
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        JsonFields f = Params.fields(key, applications.get(0));
        return new PassiveRageEffect(key, Math.min(1.0, Params.sum(key, applications, "chance", 0.0, 1.0)), (float)f.number("damage", 2.0, 0.0, 100.0));
    }

    @Override
    public void apply(EffectContext ctx) {
        for (ServerLevel level : ctx.server().getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                this.enrage(entity);
            }
        }
    }

    @Override
    public void onEntityLoad(EffectContext ctx, Entity entity) {
        this.enrage(entity);
    }

    static double share(UUID id) {
        long h = id.getMostSignificantBits() * -7046029254386353131L ^ id.getLeastSignificantBits();
        h ^= h >>> 33;
        h *= -49064778989728563L;
        h ^= h >>> 33;
        h *= -4265267296055464877L;
        h ^= h >>> 33;
        return (double)(h >>> 11) * (double)1.110223E-16f;
    }

    private void enrage(Entity entity) {
        Animal animal;
        block6: {
            block5: {
                if (!(entity instanceof Animal)) break block5;
                animal = (Animal)entity;
                if (!(entity instanceof Enemy) && !(entity instanceof NeutralMob) && !TheHorseEffect.isTheHorse(entity)) break block6;
            }
            return;
        }
        if (PassiveRageEffect.share(entity.getUUID()) >= this.chance) {
            return;
        }
        GoalSelector goals = ((MobAccessor)animal).wildcards$goalSelector();
        for (WrappedGoal wrapped : goals.getAvailableGoals()) {
            if (!(wrapped.getGoal() instanceof RageGoal)) continue;
            return;
        }
        goals.addGoal(1, (Goal)new RageGoal(animal, this.damage));
    }

    @Override
    public List<String> describeArgs() {
        return List.of(Fmt.percent(this.chance));
    }

    private static final class RageGoal
    extends Goal {
        private final Animal mob;
        private final float damage;
        private Player target;
        private int cooldown;

        RageGoal(Animal mob, float damage) {
            this.mob = mob;
            this.damage = damage;
            this.setFlags(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK));
        }

        public boolean canUse() {
            this.target = this.mob.level().getNearestPlayer(this.mob.getX(), this.mob.getY(), this.mob.getZ(), 16.0, EntitySelector.NO_CREATIVE_OR_SPECTATOR);
            return this.target != null && this.target.isAlive();
        }

        public boolean canContinueToUse() {
            return this.target != null && this.target.isAlive() && !this.target.isCreative() && !this.target.isSpectator() && this.mob.distanceToSqr((Entity)this.target) < 576.0;
        }

        public void stop() {
            this.target = null;
            this.mob.getNavigation().stop();
        }

        public void tick() {
            Level level;
            if (this.target == null) {
                return;
            }
            this.mob.getLookControl().setLookAt((Entity)this.target);
            if (this.mob.tickCount % 10 == 0 && (level = this.mob.level()) instanceof ServerLevel) {
                ServerLevel level2 = (ServerLevel)level;
                level2.sendParticles((ParticleOptions)ParticleTypes.ANGRY_VILLAGER, this.mob.getX(), this.mob.getY() + (double)this.mob.getBbHeight() + 0.2, this.mob.getZ(), 1, 0.2, 0.1, 0.2, 0.0);
            }
            this.mob.getNavigation().moveTo((Entity)this.target, 1.3);
            if (this.cooldown > 0) {
                --this.cooldown;
            }
            if (this.cooldown == 0 && this.mob.distanceToSqr((Entity)this.target) < 4.0 && (level = this.target) instanceof ServerPlayer) {
                ServerPlayer player = (ServerPlayer)level;
                player.hurtServer(player.level(), this.mob.damageSources().mobAttack((LivingEntity)this.mob), this.damage);
                this.cooldown = 20;
            }
        }
    }
}

