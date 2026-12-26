/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.entity.npc.villager.AbstractVillager
 *  net.minecraft.world.entity.player.Player
 *  net.minecraft.world.item.trading.MerchantOffer
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.mixin;

import dev.hungg.Wildcards;
import dev.hungg.effect.EffectHooks;
import dev.hungg.trigger.Triggers;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={AbstractVillager.class})
public abstract class AbstractVillagerMixin {
    @Inject(method={"setTradingPlayer"}, at={@At(value="HEAD")})
    private void wildcards$unlockOffers(Player player, CallbackInfo ci) {
        AbstractVillager self = (AbstractVillager)this;
        if (player == null || self.level().isClientSide() || !EffectHooks.infiniteStock()) {
            return;
        }
        try {
            for (MerchantOffer offer : self.getOffers()) {
                offer.resetUses();
            }
        }
        catch (RuntimeException runtimeException) {
            // empty catch block
        }
    }

    @Inject(method={"notifyTrade"}, at={@At(value="HEAD")})
    private void wildcards$onTrade(MerchantOffer offer, CallbackInfo ci) {
        try {
            Triggers.onTrade(((AbstractVillager)this).getTradingPlayer());
        }
        catch (RuntimeException e) {
            Wildcards.LOGGER.error("Wildcards trade hook failed", (Throwable)e);
        }
    }
}

