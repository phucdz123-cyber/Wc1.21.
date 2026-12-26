package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {

    @Shadow
    public abstract void setDayTime(long timeOfDay);

    @Inject(method = "tick", at = @At("TAIL"))
    private void wildcards$sleepToNight(CallbackInfo ci) {
        ServerLevel self = (ServerLevel) (Object) this;
        if (EffectHooks.sleepAnytime() && self.isDay()) {
            long dayTime = self.getDayTime();
            long timeOfDay = dayTime % 24000L;
            if (timeOfDay < 13000L) {
                self.setDayTime(dayTime - timeOfDay + 13000L);
            }
        }
    }
}