/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.multiplayer.ClientLevel
 *  net.minecraft.util.ARGB
 *  net.minecraft.util.Mth
 *  net.minecraft.world.level.Level
 *  org.joml.Vector3f
 *  org.joml.Vector3fc
 *  org.joml.Vector4f
 *  org.joml.Vector4fc
 */
package dev.hungg.client;

import dev.hungg.client.ClientRun;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

public final class BloodMoonTint {
    private static final Vector3fc RED_SKY = new Vector3f(0.55f, 0.03f, 0.03f);
    private static final Vector3fc RED_FOG = new Vector3f(0.38f, 0.02f, 0.02f);
    private static final Vector3fc RED_CLOUD = new Vector3f(0.42f, 0.05f, 0.05f);

    private BloodMoonTint() {
    }

    private static boolean active(ClientLevel level) {
        return ClientRun.bloodMoon() && level.dimension() == Level.OVERWORLD;
    }

    private static float darkness(float r, float g, float b) {
        float luminance = 0.2126f * r + 0.7152f * g + 0.0722f * b;
        return Mth.clamp((float)(1.0f - luminance * 3.0f), (float)0.0f, (float)1.0f);
    }

    public static Vector3fc sky(ClientLevel level, Vector3fc color) {
        if (!BloodMoonTint.active(level)) {
            return color;
        }
        float t = BloodMoonTint.darkness(color.x(), color.y(), color.z()) * 0.95f;
        return t <= 0.0f ? color : ARGB.srgbLerp((float)t, (Vector3fc)color, (Vector3fc)RED_SKY);
    }

    public static Vector3fc fog(ClientLevel level, Vector3fc color) {
        if (!BloodMoonTint.active(level)) {
            return color;
        }
        float t = BloodMoonTint.darkness(color.x(), color.y(), color.z()) * 0.9f;
        return t <= 0.0f ? color : ARGB.srgbLerp((float)t, (Vector3fc)color, (Vector3fc)RED_FOG);
    }

    public static Vector4fc cloud(ClientLevel level, Vector4fc color) {
        if (!BloodMoonTint.active(level)) {
            return color;
        }
        float t = BloodMoonTint.darkness(color.x(), color.y(), color.z()) * 0.8f;
        if (t <= 0.0f) {
            return color;
        }
        Vector3fc mixed = ARGB.srgbLerp((float)t, (Vector3fc)new Vector3f(color.x(), color.y(), color.z()), (Vector3fc)RED_CLOUD);
        return new Vector4f(mixed.x(), mixed.y(), mixed.z(), color.w());
    }
}

