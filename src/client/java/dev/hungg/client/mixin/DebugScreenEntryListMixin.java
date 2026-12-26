/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.gui.components.debug.DebugScreenEntryList
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import dev.hungg.client.chaos.NoF3;
import net.minecraft.client.gui.components.debug.DebugScreenEntryList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={DebugScreenEntryList.class})
public abstract class DebugScreenEntryListMixin {
    @Inject(method={"setOverlayVisible"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$noOverlay(boolean visible, CallbackInfo ci) {
        if (!visible || !ClientRun.has("wildcards:no_f3")) {
            return;
        }
        NoF3.denied();
        ci.cancel();
    }
}

