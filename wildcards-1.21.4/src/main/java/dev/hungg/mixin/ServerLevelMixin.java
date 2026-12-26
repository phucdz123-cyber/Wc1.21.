package dev.hungg.mixin;

import dev.hungg.effect.EffectHooks;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.clock.ClockTimeMarker;
import net.minecraft.world.clock.ClockTimeMarkers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
   @ModifyArg(
      method = "tick",
      index = 1,
      at = @At(
         value = "INVOKE",
         target = "Lnet/minecraft/world/clock/ServerClockManager;moveToTimeMarker(Lnet/minecraft/core/Holder;Lnet/minecraft/resources/ResourceKey;)Lnet/minecraft/world/clock/ServerClockManager$MoveResult;"
      )
   )
   private ResourceKey<ClockTimeMarker> wildcards$sleepToNight(ResourceKey<ClockTimeMarker> marker) {
      return EffectHooks.sleepAnytime() && !((ServerLevel)this).isDarkOutside() ? ClockTimeMarkers.NIGHT : marker;
   }
}
