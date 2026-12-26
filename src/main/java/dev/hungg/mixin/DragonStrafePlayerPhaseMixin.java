/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.llamalad7.mixinextras.injector.wrapoperation.Operation
 *  com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.boss.enderdragon.phases.DragonStrafePlayerPhase
 *  net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 */
package dev.hungg.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.hungg.effect.DragonBarrage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonStrafePlayerPhase;
import net.minecraft.world.entity.projectile.hurtingprojectile.DragonFireball;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value={DragonStrafePlayerPhase.class})
public abstract class DragonStrafePlayerPhaseMixin {
    @WrapOperation(method={"doServerTick"}, at={@At(value="INVOKE", target="Lnet/minecraft/server/level/ServerLevel;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z")})
    private boolean wildcards$barrage(ServerLevel level, Entity entity, Operation<Boolean> original) {
        if (entity instanceof DragonFireball) {
            DragonFireball ball = (DragonFireball)entity;
            try {
                DragonBarrage.shoot(level, ball);
            }
            catch (RuntimeException runtimeException) {
                // empty catch block
            }
        }
        return (Boolean)original.call(new Object[]{level, entity});
    }
}

