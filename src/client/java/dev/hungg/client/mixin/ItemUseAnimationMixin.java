/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.world.item.Item
 *  net.minecraft.world.item.ItemStack
 *  net.minecraft.world.item.ItemUseAnimation
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={Item.class})
public abstract class ItemUseAnimationMixin {
    @Inject(method={"getUseAnimation"}, at={@At(value="RETURN")}, cancellable=true)
    private void wildcards$tridentPose(ItemStack stack, CallbackInfoReturnable<ItemUseAnimation> cir) {
        if (cir.getReturnValue() == ItemUseAnimation.SPEAR && ClientRun.has("wildcards:longinus")) {
            cir.setReturnValue((Object)ItemUseAnimation.TRIDENT);
        }
    }
}

