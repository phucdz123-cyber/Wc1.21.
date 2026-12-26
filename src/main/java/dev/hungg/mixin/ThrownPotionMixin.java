/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.world.entity.Entity
 *  net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion
 *  net.minecraft.world.item.alchemy.PotionContents
 *  net.minecraft.world.item.alchemy.Potions
 *  net.minecraft.world.phys.AABB
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.AbstractThrownPotion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={AbstractThrownPotion.class})
public abstract class ThrownPotionMixin {
    @Inject(method={"affectEntitiesAround"}, at={@At(value="HEAD")})
    private void wildcards$splashWater(ServerLevel level, PotionContents potion, CallbackInfo ci) {
        if (!potion.is(Potions.WATER)) {
            return;
        }
        AbstractThrownPotion self = (AbstractThrownPotion)this;
        AABB box = self.getBoundingBox().inflate(4.0, 2.0, 4.0);
        for (ServerPlayer player : level.players()) {
            if (!box.intersects(player.getBoundingBox()) || !(self.distanceToSqr((Entity)player) < 16.0)) continue;
            EffectHooks.waterBottle(player);
        }
    }
}

