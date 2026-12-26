/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.server.level.ServerLevel
 *  net.minecraft.world.entity.boss.enderdragon.EnderDragon
 *  net.minecraft.world.entity.boss.enderdragon.phases.DragonSittingFlamingPhase
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.Shadow
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfo
 */
package dev.hungg.mixin;

import dev.hungg.effect.WorldCurse;
import dev.hungg.mixin.DragonPhaseAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.enderdragon.phases.DragonSittingFlamingPhase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value={DragonSittingFlamingPhase.class})
public abstract class DragonSittingFlamingPhaseMixin {
    @Shadow
    private int flameTicks;
    @Shadow
    private int flameCount;

    @Inject(method={"doServerTick"}, at={@At(value="TAIL")})
    private void wildcards$perchVolley(ServerLevel level, CallbackInfo ci) {
        int into = this.flameTicks - 180;
        if (this.flameCount < 4 || into < 0 || into >= 20 || into % 4 != 0) {
            return;
        }
        try {
            EnderDragon dragon = ((DragonPhaseAccessor)((Object)this)).wildcards$dragon();
            if (dragon.getPhaseManager().getCurrentPhase() != this) {
                return;
            }
            WorldCurse.perchShot(level, dragon, into / 4);
        }
        catch (RuntimeException runtimeException) {
            // empty catch block
        }
    }
}

