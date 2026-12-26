/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.player.LocalPlayer
 *  net.minecraft.core.component.DataComponents
 *  net.minecraft.world.item.component.UseEffects
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.UseEffects;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={LocalPlayer.class})
public abstract class LocalPlayerMixin {
    private boolean wildcards$shieldUp() {
        LocalPlayer self = (LocalPlayer)this;
        return ClientRun.has("wildcards:flexible_defense") && self.getUseItem().has(DataComponents.BLOCKS_ATTACKS);
    }

    private boolean wildcards$spearCharging() {
        LocalPlayer self = (LocalPlayer)this;
        return ClientRun.has("wildcards:longinus") && self.isUsingItem() && self.getUseItem().has(DataComponents.KINETIC_WEAPON);
    }

    @Inject(method={"itemUseSpeedMultiplier"}, at={@At(value="RETURN")}, cancellable=true)
    private void wildcards$useSlowdown(CallbackInfoReturnable<Float> cir) {
        if (this.wildcards$shieldUp()) {
            cir.setReturnValue((Object)Float.valueOf(1.0f));
        } else if (this.wildcards$spearCharging()) {
            cir.setReturnValue((Object)Float.valueOf(UseEffects.DEFAULT.speedMultiplier()));
        }
    }

    @Inject(method={"isSlowDueToUsingItem"}, at={@At(value="RETURN")}, cancellable=true)
    private void wildcards$sprintRule(CallbackInfoReturnable<Boolean> cir) {
        if (this.wildcards$shieldUp()) {
            cir.setReturnValue((Object)false);
        } else if (this.wildcards$spearCharging()) {
            cir.setReturnValue((Object)true);
        }
    }
}

