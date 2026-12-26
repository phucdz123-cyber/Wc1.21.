/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.world.attribute.EnvironmentAttributeSystem$Builder
 *  net.minecraft.world.attribute.EnvironmentAttributes
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.Inject
 *  org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable
 */
package dev.hungg.client.mixin;

import dev.hungg.client.BloodMoonTint;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.attribute.EnvironmentAttributes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value={ClientLevel.class})
public abstract class ClientLevelMixin {
    @Inject(method={"addEnvironmentAttributeLayers"}, at={@At(value="RETURN")})
    private void wildcards$bloodMoonLayers(EnvironmentAttributeSystem.Builder builder, CallbackInfoReturnable<EnvironmentAttributeSystem.Builder> cir) {
        ClientLevel self = (ClientLevel)this;
        builder.addTimeBasedLayer(EnvironmentAttributes.SKY_COLOR, (sky, tick) -> BloodMoonTint.sky(self, sky));
        builder.addTimeBasedLayer(EnvironmentAttributes.FOG_COLOR, (fog, tick) -> BloodMoonTint.fog(self, fog));
        builder.addTimeBasedLayer(EnvironmentAttributes.CLOUD_COLOR, (cloud, tick) -> BloodMoonTint.cloud(self, cloud));
    }
}

