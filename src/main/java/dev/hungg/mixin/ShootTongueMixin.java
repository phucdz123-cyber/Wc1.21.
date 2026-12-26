/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.Pose
 *  net.minecraft.world.entity.animal.frog.Frog
 *  net.minecraft.world.entity.animal.frog.ShootTongue
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.mixin;

import dev.hungg.effect.FrogTongue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.entity.animal.frog.ShootTongue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={ShootTongue.class})
public abstract class ShootTongueMixin {
    @Inject(method={"eatEntity"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$biteAPlayer(ServerLevel level, Frog body, CallbackInfo ci) {
        Entity target = body.getTongueTarget().orElse(null);
        if (target instanceof ServerPlayer) {
            ServerPlayer player = (ServerPlayer)target;
            FrogTongue.bite(level, body, player);
            ci.cancel();
        }
    }

    @Inject(method={"tick(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/entity/animal/frog/Frog;J)V"}, at={@At(value="TAIL")})
    private void wildcards$reelIn(ServerLevel level, Frog body, long timestamp, CallbackInfo ci) {
        ServerPlayer player;
        Object var7_5;
        if (body.getPose() == Pose.USING_TONGUE && (var7_5 = body.getTongueTarget().orElse(null)) instanceof ServerPlayer && (player = (ServerPlayer)var7_5).isAlive()) {
            FrogTongue.pull(body, player);
        }
    }
}

