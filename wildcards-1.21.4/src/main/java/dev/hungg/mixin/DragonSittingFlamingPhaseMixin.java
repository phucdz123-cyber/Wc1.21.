package dev.hungg.mixin;

import dev.hungg.effect.WorldCurse;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonSittingFlamingPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DragonSittingFlamingPhase.class)
public abstract class DragonSittingFlamingPhaseMixin {
   @Shadow
   private int flameTicks;
   @Shadow
   private int flameCount;

   @Inject(method = "doServerTick", at = @At("TAIL"))
   private void wildcards$perchVolley(ServerLevel level, CallbackInfo ci) {
      int into = this.flameTicks - 180;
      if (this.flameCount >= 4 && into >= 0 && into < 20 && into % 4 == 0) {
         try {
            EnderDragon dragon = ((DragonPhaseAccessor)this).wildcards$dragon();
            if (dragon.getPhaseManager().getCurrentPhase() != this) {
               return;
            }

            WorldCurse.perchShot(level, dragon, into / 4);
         } catch (RuntimeException var5) {
         }
      }
   }
}
