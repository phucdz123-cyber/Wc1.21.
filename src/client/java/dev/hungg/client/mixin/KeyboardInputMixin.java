/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.player.ClientInput
 *  net.minecraft.client.player.KeyboardInput
 *  net.minecraft.world.entity.player.Input
 *  net.minecraft.world.phys.Vec2
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.client.mixin;

import dev.hungg.client.ClientRun;
import java.util.ArrayDeque;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={KeyboardInput.class})
public abstract class KeyboardInputMixin
extends ClientInput {
    private static final int LAG_TICKS = 4;
    private final ArrayDeque<Input> wildcards$history = new ArrayDeque();

    @Inject(method={"tick"}, at={@At(value="TAIL")})
    private void wildcards$changeKeys(CallbackInfo ci) {
        if (ClientRun.has("wildcards:smash_bros")) {
            Input keys = this.keyPresses;
            this.keyPresses = new Input(keys.backward(), keys.forward(), keys.right(), keys.left(), keys.jump(), keys.shift(), keys.sprint());
            this.moveVector = new Vec2(-this.moveVector.x, -this.moveVector.y);
        }
        if (ClientRun.has("wildcards:input_lag")) {
            Input late;
            this.wildcards$history.addLast(this.keyPresses);
            while (this.wildcards$history.size() > 5) {
                this.wildcards$history.pollFirst();
            }
            this.keyPresses = late = this.wildcards$history.peekFirst();
            this.moveVector = new Vec2(KeyboardInputMixin.wildcards$impulse(late.left(), late.right()), KeyboardInputMixin.wildcards$impulse(late.forward(), late.backward())).normalized();
        } else if (!this.wildcards$history.isEmpty()) {
            this.wildcards$history.clear();
        }
    }

    private static float wildcards$impulse(boolean positive, boolean negative) {
        if (positive == negative) {
            return 0.0f;
        }
        return positive ? 1.0f : -1.0f;
    }
}

