/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.Mob
 *  net.minecraft.world.entity.ai.goal.Goal
 *  net.minecraft.world.entity.ai.goal.Goal$Flag
 */
package dev.hungg.effect.types;

import dev.hungg.effect.types.TheHorseEffect;
import java.util.EnumSet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;

final class HorseFollowGoal
extends Goal {
    private static final double START_DISTANCE_SQ = 9.0;
    private static final double STOP_DISTANCE_SQ = 4.0;
    private final Mob mob;
    private int repath;

    HorseFollowGoal(Mob mob) {
        this.mob = mob;
        this.setFlags(EnumSet.of(Goal.Flag.MOVE));
    }

    private ServerPlayer target() {
        return TheHorseEffect.targetOf(this.mob);
    }

    public boolean canUse() {
        ServerPlayer target = this.target();
        return target != null && !this.mob.isVehicle() && this.mob.level() == target.level() && this.mob.distanceToSqr((Entity)target) > 9.0;
    }

    public boolean canContinueToUse() {
        ServerPlayer target = this.target();
        return target != null && !this.mob.isVehicle() && this.mob.level() == target.level() && this.mob.distanceToSqr((Entity)target) > 4.0;
    }

    public void start() {
        this.repath = 0;
    }

    public void tick() {
        ServerPlayer target = this.target();
        if (target == null || --this.repath > 0) {
            return;
        }
        this.repath = 10;
        this.mob.getNavigation().moveTo((Entity)target, 1.0);
    }

    public void stop() {
        this.mob.getNavigation().stop();
    }
}

