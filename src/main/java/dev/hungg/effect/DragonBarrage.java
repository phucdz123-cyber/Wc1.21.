/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.LivingEntity
 *  net.minecraft.world.entity.boss.enderdragon.EnderDragon
 *  net.minecraft.world.entity.boss.enderdragon.EnderDragonPart
 *  net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball
 *  net.minecraft.world.level.Level
 *  net.minecraft.world.phys.Vec3
 */
package dev.hungg.effect;

import dev.hungg.effect.EffectManager;
import dev.hungg.effect.WorldCurse;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class DragonBarrage {
    public static final String FLAG = "fireball_barrage";
    private static final double SPEED = 1.5;
    private static final double FAN_DEGREES = 20.0;

    private DragonBarrage() {
    }

    static boolean active() {
        EffectManager manager = EffectManager.current();
        return manager != null && manager.hasFlag(FLAG);
    }

    public static void shoot(ServerLevel level, DragonFireball ball) {
        Entity entity;
        if (!DragonBarrage.active() || !((entity = ball.getOwner()) instanceof LivingEntity)) {
            return;
        }
        LivingEntity owner = (LivingEntity)entity;
        Vec3 move = ball.getDeltaMovement();
        DragonBarrage.faster(ball);
        for (int side = -1; side <= 1; side += 2) {
            double angle = Math.toRadians(20.0 * (double)side);
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            Vec3 turned = new Vec3(move.x * cos - move.z * sin, move.y, move.x * sin + move.z * cos);
            DragonFireball extra = new DragonFireball((Level)level, owner, turned);
            extra.snapTo(ball.getX(), ball.getY(), ball.getZ(), 0.0f, 0.0f);
            DragonBarrage.faster(extra);
            level.addFreshEntity((Entity)extra);
        }
    }

    private static void faster(DragonFireball ball) {
        ball.accelerationPower *= 1.5;
        ball.setDeltaMovement(ball.getDeltaMovement().scale(1.5));
    }

    public static boolean passesThrough(Entity projectile, Entity target) {
        if (!(projectile instanceof DragonFireball) || !(target instanceof EnderDragon) && !(target instanceof EnderDragonPart)) {
            return false;
        }
        return DragonBarrage.active() || WorldCurse.endCurse();
    }
}

