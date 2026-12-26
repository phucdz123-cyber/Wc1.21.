package dev.hungg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class FistFire {
   public static final String CARD = "wildcards:flaming_fist";
   private static final int FULL_BRIGHT = 15728880;
   private static final ThreadLocal<Vector3f> UP = ThreadLocal.withInitial(Vector3f::new);

   private FistFire() {
   }

   public static boolean active() {
      return ClientRun.has("wildcards:flaming_fist");
   }

   public static void draw(PoseStack poseStack, SubmitNodeCollector collector, float length) {
      float half = 0.22F * length;
      submit(poseStack, collector, (pose, builder, sprite) -> {
         sheet(builder, pose, sprite, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, half, length);
         sheet(builder, pose, sprite, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, half, length);
      });
   }

   public static void drawAround(PoseStack poseStack, SubmitNodeCollector collector, ItemStackRenderState item) {
      if (!item.isEmpty()) {
         AABB box = item.getModelBoundingBox();
         float height = (float)box.getYsize() * 0.75F;
         float cx = (float)box.getCenter().x;
         float cz = (float)box.getCenter().z;
         float bottom = (float)box.minY;
         float half = Math.max((float)Math.max(box.getXsize(), box.getZsize()), 0.3F) * 0.55F;
         submit(poseStack, collector, (pose, builder, sprite) -> {
            sheet(builder, pose, sprite, cx, bottom, cz, 1.0F, 0.0F, half, height);
            sheet(builder, pose, sprite, cx, bottom, cz, 0.5F, 0.866F, half, height);
            sheet(builder, pose, sprite, cx, bottom, cz, -0.5F, 0.866F, half, height);
         });
      }
   }

   private static void submit(PoseStack poseStack, SubmitNodeCollector collector, FistFire.Shapes shapes) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null) {
         TextureAtlasSprite sprite = mc.getAtlasManager().get(ModelBakery.FIRE_0);
         collector.submitCustomGeometry(poseStack, RenderTypes.entityCutoutCull(TextureAtlas.LOCATION_BLOCKS), (pose, builder) -> {
            pose.pose().invert(new Matrix4f()).transformDirection(UP.get().set(0.0F, 1.0F, 0.0F)).normalize();
            shapes.build(pose, builder, sprite);
         });
      }
   }

   private static void sheet(
      VertexConsumer builder, Pose pose, TextureAtlasSprite sprite, float x, float y, float z, float cos, float sin, float half, float height
   ) {
      float u0 = sprite.getU0();
      float u1 = sprite.getU1();
      float v0 = sprite.getV0();
      float v1 = sprite.getV1();
      float lx = x - half * cos;
      float lz = z - half * sin;
      float rx = x + half * cos;
      float rz = z + half * sin;
      float top = y + height;
      vertex(builder, pose, lx, y, lz, u1, v1);
      vertex(builder, pose, rx, y, rz, u0, v1);
      vertex(builder, pose, rx, top, rz, u0, v0);
      vertex(builder, pose, lx, top, lz, u1, v0);
      vertex(builder, pose, rx, y, rz, u0, v1);
      vertex(builder, pose, lx, y, lz, u1, v1);
      vertex(builder, pose, lx, top, lz, u1, v0);
      vertex(builder, pose, rx, top, rz, u0, v0);
   }

   private static void vertex(VertexConsumer builder, Pose pose, float x, float y, float z, float u, float v) {
      builder.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setUv1(0, 10).setLight(15728880).setNormal(pose, UP.get().x, UP.get().y, UP.get().z);
   }

   private interface Shapes {
      void build(Pose var1, VertexConsumer var2, TextureAtlasSprite var3);
   }
}
