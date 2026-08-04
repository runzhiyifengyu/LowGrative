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
 * 飞行姿态下根据 pitch/yaw/roll 角动态调整碰撞箱，完全包裹旋转后的身体 OBB。
 * 使用与 calculatePlayerOBB 一致的 YXZ 欧拉角顺序：
 * roll 绕前轴(Z) -> pitch 绕右轴(X) -> yaw 绕上轴(Y)。
 */
@Mixin(Entity.class)
public abstract class EntityDimensionsMixin {

    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true)
    private void modifyFlyingDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (!((Object) this instanceof LocalPlayer player)) return;
        if (pose != Pose.FALL_FLYING) return;

        float pitch = player.getXRot();
        float yaw   = player.getYRot();
        float roll  = RollController.getRoll();

        float pitchRad = (float) Math.toRadians(pitch);
        float yawRad   = (float) Math.toRadians(yaw);
        float rollRad  = (float) Math.toRadians(roll);

        // 玩家身体原始尺寸（站立时）
        float bodyWidth  = 0.6f;   // X 方向宽度
        float bodyHeight = 1.8f;   // Y 方向高度
        float bodyDepth  = 0.6f;   // Z 方向厚度

        float cosPitch = (float) Math.cos(pitchRad);
        float sinPitch = (float) Math.sin(pitchRad);
        float cosYaw   = (float) Math.cos(yawRad);
        float sinYaw   = (float) Math.sin(yawRad);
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

        // 对每个角点应用 YXZ 旋转（roll -> pitch -> yaw）
        for (float[] corner : corners) {
            float x = corner[0];
            float y = corner[1];
            float z = corner[2];

            // 1. roll：绕前轴 Z 旋转（翻滚）
            float x1 = x * cosRoll - y * sinRoll;
            float y1 = x * sinRoll + y * cosRoll;
            float z1 = z;

            // 2. pitch：绕右轴 X 旋转（俯仰）
            float y2 = y1 * cosPitch - z1 * sinPitch;
            float z2 = y1 * sinPitch + z1 * cosPitch;
            float x2 = x1;

            // 3. yaw：绕上轴 Y 旋转（朝向）
            float x3 = x2 * cosYaw + z2 * sinYaw;
            float z3 = -x2 * sinYaw + z2 * cosYaw;
            float y3 = y2;

            minX = Math.min(minX, x3);
            maxX = Math.max(maxX, x3);
            minY = Math.min(minY, y3);
            maxY = Math.max(maxY, y3);
            minZ = Math.min(minZ, z3);
            maxZ = Math.max(maxZ, z3);
        }

        // EntityDimensions.width 同时用于 X 和 Z 方向，取两者较大值保证完全包裹
        float finalWidth  = Math.max(maxX - minX, maxZ - minZ) + 0.05f;  // 加余量
        float finalHeight = maxY - minY + 0.05f;

        cir.setReturnValue(EntityDimensions.scalable(finalWidth, finalHeight));
    }
}
