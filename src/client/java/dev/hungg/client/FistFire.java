/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.mojang.blaze3d.vertex.PoseStack
 *  com.mojang.blaze3d.vertex.PoseStack$Pose
 *  com.mojang.blaze3d.vertex.VertexConsumer
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.renderer.SubmitNodeCollector
 *  net.minecraft.client.renderer.item.ItemStackRenderState
 *  net.minecraft.client.renderer.rendertype.RenderTypes
 *  net.minecraft.client.renderer.texture.TextureAtlas
 *  net.minecraft.client.renderer.texture.TextureAtlasSprite
 *  net.minecraft.client.resources.model.ModelBakery
 *  net.minecraft.resources.Identifier
 *  net.minecraft.world.phys.AABB
 *  org.joml.Matrix4f
 *  org.joml.Vector3f
 */
package dev.hungg.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.hungg.client.ClientRun;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class FistFire {
    public static final String CARD = "wildcards:flaming_fist";
    private static final int FULL_BRIGHT = 0xF000F0;
    private static final ThreadLocal<Vector3f> UP = ThreadLocal.withInitial(Vector3f::new);

    private FistFire() {
    }

    public static boolean active() {
        return ClientRun.has(CARD);
    }

    public static void draw(PoseStack poseStack, SubmitNodeCollector collector, float length) {
        float half = 0.22f * length;
        FistFire.submit(poseStack, collector, (pose, builder, sprite) -> {
            FistFire.sheet(builder, pose, sprite, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, half, length);
            FistFire.sheet(builder, pose, sprite, 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, half, length);
        });
    }

    public static void drawAround(PoseStack poseStack, SubmitNodeCollector collector, ItemStackRenderState item) {
        if (item.isEmpty()) {
            return;
        }
        AABB box = item.getModelBoundingBox();
        float height = (float)box.getYsize() * 0.75f;
        float cx = (float)box.getCenter().x;
        float cz = (float)box.getCenter().z;
        float bottom = (float)box.minY;
        float half = Math.max((float)Math.max(box.getXsize(), box.getZsize()), 0.3f) * 0.55f;
        FistFire.submit(poseStack, collector, (pose, builder, sprite) -> {
            FistFire.sheet(builder, pose, sprite, cx, bottom, cz, 1.0f, 0.0f, half, height);
            FistFire.sheet(builder, pose, sprite, cx, bottom, cz, 0.5f, 0.866f, half, height);
            FistFire.sheet(builder, pose, sprite, cx, bottom, cz, -0.5f, 0.866f, half, height);
        });
    }

    private static void submit(PoseStack poseStack, SubmitNodeCollector collector, Shapes shapes) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        TextureAtlasSprite sprite = mc.getAtlasManager().get(ModelBakery.FIRE_0);
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutoutCull((Identifier)TextureAtlas.LOCATION_BLOCKS), (pose, builder) -> {
            pose.pose().invert(new Matrix4f()).transformDirection(UP.get().set(0.0f, 1.0f, 0.0f)).normalize();
            shapes.build(pose, builder, sprite);
        });
    }

    private static void sheet(VertexConsumer builder, PoseStack.Pose pose, TextureAtlasSprite sprite, float x, float y, float z, float cos, float sin, float half, float height) {
        float u0 = sprite.getU0();
        float u1 = sprite.getU1();
        float v0 = sprite.getV0();
        float v1 = sprite.getV1();
        float lx = x - half * cos;
        float lz = z - half * sin;
        float rx = x + half * cos;
        float rz = z + half * sin;
        float top = y + height;
        FistFire.vertex(builder, pose, lx, y, lz, u1, v1);
        FistFire.vertex(builder, pose, rx, y, rz, u0, v1);
        FistFire.vertex(builder, pose, rx, top, rz, u0, v0);
        FistFire.vertex(builder, pose, lx, top, lz, u1, v0);
        FistFire.vertex(builder, pose, rx, y, rz, u0, v1);
        FistFire.vertex(builder, pose, lx, y, lz, u1, v1);
        FistFire.vertex(builder, pose, lx, top, lz, u1, v0);
        FistFire.vertex(builder, pose, rx, top, rz, u0, v0);
    }

    private static void vertex(VertexConsumer builder, PoseStack.Pose pose, float x, float y, float z, float u, float v) {
        builder.addVertex(pose, x, y, z).setColor(-1).setUv(u, v).setUv1(0, 10).setLight(0xF000F0).setNormal(pose, FistFire.UP.get().x, FistFire.UP.get().y, FistFire.UP.get().z);
    }

    private static interface Shapes {
        public void build(PoseStack.Pose var1, VertexConsumer var2, TextureAtlasSprite var3);
    }
}

