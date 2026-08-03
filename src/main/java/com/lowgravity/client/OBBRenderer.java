package com.lowgravity.client;

import com.lowgravity.client.OBBCollision.OBBData;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 渲染玩家飞行时的 OBB 碰撞箱（绿色线框）
 */
public class OBBRenderer {

    /**
     * 在调试模式下渲染 OBB
     * 应该从渲染事件或 Mixin 调用
     */
    public static void renderOBB(PoseStack poseStack, MultiBufferSource bufferSource, LocalPlayer player, Vec3 cameraPos) {
        if (!player.isFallFlying()) return;

        float pitch = player.getXRot();
        float yaw = player.getYRot();
        float roll = RollController.getRoll();

        OBBData obb = OBBCollision.calculatePlayerOBB(player, pitch, yaw, roll);

        // 计算 OBB 的 8 个顶点
        Vec3[] corners = calculateOBBCorners(obb);

        // 转换到相机坐标系
        Vec3 offset = obb.center.subtract(cameraPos);

        poseStack.pushPose();
        poseStack.translate(offset.x, offset.y, offset.z);

        VertexConsumer consumer = bufferSource.getBuffer(RenderType.lines());
        Matrix4f matrix = poseStack.last().pose();

        // 画 12 条边（绿色）
        float r = 0.0f, g = 1.0f, b = 0.0f, a = 1.0f;

        // 底面 4 条边
        drawLine(consumer, matrix, corners[0], corners[1], r, g, b, a, offset);
        drawLine(consumer, matrix, corners[1], corners[3], r, g, b, a, offset);
        drawLine(consumer, matrix, corners[3], corners[2], r, g, b, a, offset);
        drawLine(consumer, matrix, corners[2], corners[0], r, g, b, a, offset);

        // 顶面 4 条边
        drawLine(consumer, matrix, corners[4], corners[5], r, g, b, a, offset);
        drawLine(consumer, matrix, corners[5], corners[7], r, g, b, a, offset);
        drawLine(consumer, matrix, corners[7], corners[6], r, g, b, a, offset);
        drawLine(consumer, matrix, corners[6], corners[4], r, g, b, a, offset);

        // 连接顶底的 4 条边
        drawLine(consumer, matrix, corners[0], corners[4], r, g, b, a, offset);
        drawLine(consumer, matrix, corners[1], corners[5], r, g, b, a, offset);
        drawLine(consumer, matrix, corners[2], corners[6], r, g, b, a, offset);
        drawLine(consumer, matrix, corners[3], corners[7], r, g, b, a, offset);

        poseStack.popPose();
    }

    /**
     * 计算 OBB 的 8 个顶点世界坐标
     */
    private static Vec3[] calculateOBBCorners(OBBData obb) {
        Vec3 center = obb.center;
        Vec3 axisX = obb.axisX;
        Vec3 axisY = obb.axisY;
        Vec3 axisZ = obb.axisZ;
        Vec3 half = obb.halfExtents;

        Vec3[] corners = new Vec3[8];
        
        // 按照二进制编码：xyz
        for (int i = 0; i < 8; i++) {
            double signX = (i & 1) == 0 ? -1 : 1;
            double signY = (i & 2) == 0 ? -1 : 1;
            double signZ = (i & 4) == 0 ? -1 : 1;

            corners[i] = center
                .add(axisX.scale(signX * half.x))
                .add(axisY.scale(signY * half.y))
                .add(axisZ.scale(signZ * half.z));
        }

        return corners;
    }

    /**
     * 画一条线
     */
    private static void drawLine(VertexConsumer consumer, Matrix4f matrix, Vec3 start, Vec3 end, 
                                 float r, float g, float b, float a, Vec3 offset) {
        Vec3 s = start.subtract(offset);
        Vec3 e = end.subtract(offset);

        consumer.addVertex(matrix, (float) s.x, (float) s.y, (float) s.z)
                .setColor(r, g, b, a)
                .setNormal(0, 1, 0);

        consumer.addVertex(matrix, (float) e.x, (float) e.y, (float) e.z)
                .setColor(r, g, b, a)
                .setNormal(0, 1, 0);
    }
}
