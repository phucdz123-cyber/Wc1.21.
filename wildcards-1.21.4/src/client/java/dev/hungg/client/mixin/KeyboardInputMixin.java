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

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin extends ClientInput {
   private static final int LAG_TICKS = 4;
   private final ArrayDeque<Input> wildcards$history = new ArrayDeque<>();

   @Inject(method = "tick", at = @At("TAIL"))
   private void wildcards$changeKeys(CallbackInfo ci) {
      if (ClientRun.has("wildcards:smash_bros")) {
         Input keys = this.keyPresses;
         this.keyPresses = new Input(keys.backward(), keys.forward(), keys.right(), keys.left(), keys.jump(), keys.shift(), keys.sprint());
         this.moveVector = new Vec2(-this.moveVector.x, -this.moveVector.y);
      }

      if (ClientRun.has("wildcards:input_lag")) {
         this.wildcards$history.addLast(this.keyPresses);

         while (this.wildcards$history.size() > 5) {
            this.wildcards$history.pollFirst();
         }

         Input late = this.wildcards$history.peekFirst();
         this.keyPresses = late;
         this.moveVector = new Vec2(wildcards$impulse(late.left(), late.right()), wildcards$impulse(late.forward(), late.backward())).normalized();
      } else if (!this.wildcards$history.isEmpty()) {
         this.wildcards$history.clear();
      }
   }

   private static float wildcards$impulse(boolean positive, boolean negative) {
      if (positive == negative) {
         return 0.0F;
      } else {
         return positive ? 1.0F : -1.0F;
      }
   }
}
