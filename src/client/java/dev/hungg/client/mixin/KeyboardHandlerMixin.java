/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.KeyboardHandler
 *  net.minecraft.client.input.KeyEvent
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import dev.hungg.client.chaos.NoF3;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={KeyboardHandler.class})
public abstract class KeyboardHandlerMixin {
    @Inject(method={"handleDebugKeys"}, at={@At(value="HEAD")}, cancellable=true)
    private void wildcards$noDebugKeys(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!ClientRun.has("wildcards:no_f3")) {
            return;
        }
        NoF3.denied();
        cir.setReturnValue((Object)false);
    }
}

