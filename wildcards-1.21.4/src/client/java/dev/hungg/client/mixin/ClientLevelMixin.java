package dev.hungg.client.mixin;

import dev.hungg.client.BloodMoonTint;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.attribute.EnvironmentAttributeSystem.Builder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {
   @Inject(method = "addEnvironmentAttributeLayers", at = @At("RETURN"))
   private void wildcards$bloodMoonLayers(Builder builder, CallbackInfoReturnable<Builder> cir) {
      ClientLevel self = (ClientLevel)this;
      builder.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR, (sky, tick) -> BloodMoonTint.sky(self, sky));
      builder.addTimeBasedLayer(EnvironmentAttributes.FOG_COLOR, (fog, tick) -> BloodMoonTint.fog(self, fog));
      builder.addTimeBasedLayer(EnvironmentAttributes.CLOUD_COLOR, (cloud, tick) -> BloodMoonTint.cloud(self, cloud));
   }
}
