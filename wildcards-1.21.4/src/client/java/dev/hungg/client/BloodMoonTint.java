package dev.hungg.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

public final class BloodMoonTint {
   private static final Vector3fc RED_SKY = new Vector3f(0.55F, 0.03F, 0.03F);
   private static final Vector3fc RED_FOG = new Vector3f(0.38F, 0.02F, 0.02F);
   private static final Vector3fc RED_CLOUD = new Vector3f(0.42F, 0.05F, 0.05F);

   private BloodMoonTint() {
   }

   private static boolean active(ClientLevel level) {
      return ClientRun.bloodMoon() && level.dimension() == Level.OVERWORLD;
   }

   private static float darkness(float r, float g, float b) {
      float luminance = 0.2126F * r + 0.7152F * g + 0.0722F * b;
      return Mth.clamp(1.0F - luminance * 3.0F, 0.0F, 1.0F);
   }

   public static Vector3fc sky(ClientLevel level, Vector3fc color) {
      if (!active(level)) {
         return color;
      }

      float t = darkness(color.x(), color.y(), color.z()) * 0.95F;
      return t <= 0.0F ? color : ARGB.srgbLerp(t, color, RED_SKY);
   }

   public static Vector3fc fog(ClientLevel level, Vector3fc color) {
      if (!active(level)) {
         return color;
      }

      float t = darkness(color.x(), color.y(), color.z()) * 0.9F;
      return t <= 0.0F ? color : ARGB.srgbLerp(t, color, RED_FOG);
   }

   public static Vector4fc cloud(ClientLevel level, Vector4fc color) {
      if (!active(level)) {
         return color;
      }

      float t = darkness(color.x(), color.y(), color.z()) * 0.8F;
      if (t <= 0.0F) {
         return color;
      }

      Vector3fc mixed = ARGB.srgbLerp(t, new Vector3f(color.x(), color.y(), color.z()), RED_CLOUD);
      return new Vector4f(mixed.x(), mixed.y(), mixed.z(), color.w());
   }
}
