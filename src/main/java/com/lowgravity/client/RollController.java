package com.lowgravity.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * 管理玩家飞行时的 roll（翻滚）角度
 * 根据玩家的移动方向和速度平滑计算翻滚角度
 */
public class RollController {

    // 当前 roll 角度（度）
    private static float currentRoll = 0f;
    // 上一帧 roll 角度，用于插值渲染
    private static float prevRoll = 0f;

    // roll 角度限制（最大倾斜角度）
    private static final float MAX_ROLL = 90f;
    // roll 平滑速度（每 tick 最多变化的角度）
    private static final float ROLL_SPEED = 4f;
    // 回正速度
    private static final float ROLL_RETURN_SPEED = 3f;

    /**
     * 每 tick 更新 roll 角度
     * 根据玩家横向速度决定向哪边翻滚
     */
    public static void tick() {
        prevRoll = currentRoll;

        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;

        if (player == null || !player.isFallFlying()) {
            // 不在飞行状态，平滑回正
            currentRoll = smoothTowards(currentRoll, 0f, ROLL_RETURN_SPEED);
            return;
        }

        Vec3 velocity = player.getDeltaMovement();
        float yawRad = (float) Math.toRadians(player.getYRot());

        // 将速度投影到玩家的局部左右轴（水平方向）
        // 右向量 = (cos(yaw), 0, -sin(yaw))（Minecraft 坐标系：yaw=0 朝 -Z，右侧为 +X）
        double rightX = Math.cos(yawRad);
        double rightZ = -Math.sin(yawRad);
        double lateralSpeed = velocity.x * rightX + velocity.z * rightZ;

        // 根据横向速度计算目标 roll 角度
        // 向右移动（正 lateralSpeed）→ 向右翻滚（正 roll）
        float targetRoll = (float) (lateralSpeed * 60f); // 系数可调整
        targetRoll = Math.max(-MAX_ROLL, Math.min(MAX_ROLL, targetRoll));

        // 平滑插值到目标角度
        currentRoll = smoothTowards(currentRoll, targetRoll, ROLL_SPEED);
    }

    /**
     * 平滑地将值移向目标
     */
    private static float smoothTowards(float current, float target, float speed) {
        float delta = target - current;
        if (Math.abs(delta) <= speed) return target;
        return current + Math.signum(delta) * speed;
    }

    /**
     * 获取当前 roll 角度（用于物理/碰撞）
     */
    public static float getRoll() {
        return currentRoll;
    }

    /**
     * 获取上一帧 roll 角度（用于渲染插值）
     */
    public static float getPrevRoll() {
        return prevRoll;
    }

    /**
     * 获取插值后的 roll 角度（用于渲染）
     * @param partialTick 渲染插值系数
     */
    public static float getInterpolatedRoll(float partialTick) {
        return prevRoll + (currentRoll - prevRoll) * partialTick;
    }

    /**
     * 重置状态
     */
    public static void reset() {
        currentRoll = 0f;
        prevRoll = 0f;
    }
}
