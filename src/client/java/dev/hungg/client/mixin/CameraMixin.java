/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Camera
 *  org.spongepowered.asm.mixin.Mixin
 *  org.spongepowered.asm.mixin.injection.At
 *  org.spongepowered.asm.mixin.injection.ModifyArg
 */
package dev.hungg.client.mixin;

import dev.hungg.client.chaos.ChaosCards;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value={Camera.class})
public abstract class CameraMixin {
    @ModifyArg(method={"setRotation"}, at={@At(value="INVOKE", target="Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;")}, index=2)
    private float wildcards$roll(float roll) {
        return roll + ChaosCards.AUSTRALIA_MODE.roll();
    }
}

