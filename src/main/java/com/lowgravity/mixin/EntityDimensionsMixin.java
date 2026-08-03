package com.lowgravity.mixin;

import com.lowgravity.client.RollController;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 注入 Entity.getDimensions()：
 * 飞行姿态下根据 pitch/roll 角动态调整碰撞箱，完全包裹旋转后的身体 OBB。
 */
@Mixin(Entity.class)
public abstract class EntityDimensionsMixin {

    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true)
    private void modifyFlyingDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (!((Object) this instanceof LocalPlayer player)) return;
        if (pose != Pose.FALL_FLYING) return;

        float pitch = player.getXRot();
        float roll  = RollController.getRoll();
        
        float pitchRad = (float) Math.toRadians(pitch);
        float rollRad  = (float) Math.toRadians(roll);

        // 玩家身体原始尺寸（站立时）
        float bodyWidth  = 0.6f;   // X 方向宽度
        float bodyHeight = 1.8f;   // Y 方向高度
        float bodyDepth  = 0.6f;   // Z 方向厚度

        // 计算旋转后的 OBB 在世界坐标系的 AABB 包围盒
        // 使用 3D 旋转矩阵计算身体 8 个顶点旋转后的包络
        float cosPitch = (float) Math.cos(pitchRad);
        float sinPitch = (float) Math.sin(pitchRad);
        float cosRoll  = (float) Math.cos(rollRad);
        float sinRoll  = (float) Math.sin(rollRad);

        // 身体的 8 个角点（相对身体中心）
        float hw = bodyWidth * 0.5f;
        float hh = bodyHeight * 0.5f;
        float hd = bodyDepth * 0.5f;

        float[][] corners = {
            {-hw, -hh, -hd}, {hw, -hh, -hd}, {-hw, hh, -hd}, {hw, hh, -hd},
            {-hw, -hh, hd},  {hw, -hh, hd},  {-hw, hh, hd},  {hw, hh, hd}
        };

        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE;
        float minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE, maxZ = -Float.MAX_VALUE;

        // 对每个角点应用旋转（简化为 pitch + roll，忽略 yaw 因为 yaw 只影响朝向不影响 AABB 大小）
        for (float[] corner : corners) {
            float x = corner[0];
            float y = corner[1];
            float z = corner[2];

            // 先绕 X 轴旋转 roll
            float y1 = y * cosRoll - z * sinRoll;
            float z1 = y * sinRoll + z * cosRoll;

            // 再绕 Z 轴旋转 pitch（实际上应该绕局部轴，这里简化）
            float x2 = x * cosPitch - y1 * sinPitch;
            float y2 = x * sinPitch + y1 * cosPitch;
            float z2 = z1;

            minX = Math.min(minX, x2);
            maxX = Math.max(maxX, x2);
            minY = Math.min(minY, y2);
            maxY = Math.max(maxY, y2);
            minZ = Math.min(minZ, z2);
            maxZ = Math.max(maxZ, z2);
        }

        float finalWidth  = maxX - minX + 0.05f;  // 加余量
        float finalHeight = maxY - minY + 0.05f;

        // 调试输出
        System.out.println("Flying AABB: roll=" + roll + ", width=" + finalWidth + ", height=" + finalHeight);

        cir.setReturnValue(EntityDimensions.scalable(finalWidth, finalHeight));
    }
}
