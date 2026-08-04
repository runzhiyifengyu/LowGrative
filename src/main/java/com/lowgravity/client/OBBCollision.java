package com.lowgravity.client;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * OBB (Oriented Bounding Box) 碰撞检测
 * 用于处理玩家旋转飞行时的精确碰撞
 */
public class OBBCollision {
    
    /**
     * 检查 OBB 是否与方块发生碰撞
     * @param center OBB 中心点
     * @param axisX X 轴方向向量（已归一化）
     * @param axisY Y 轴方向向量（已归一化）
     * @param axisZ Z 轴方向向量（已归一化）
     * @param halfExtents 半长度（宽度/2, 高度/2, 厚度/2）
     * @param level 世界
     * @param player 玩家（用于碰撞上下文）
     * @return 是否发生碰撞
     */
    public static boolean checkOBBCollision(Vec3 center, Vec3 axisX, Vec3 axisY, Vec3 axisZ, 
                                           Vec3 halfExtents, Level level, LocalPlayer player) {
        // 计算 OBB 覆盖的 AABB 范围，用于快速剔除
        // 角点到中心的距离是对角线长度 sqrt(hx²+hy²+hz²)，必须用它作为搜索半径
        double hx = halfExtents.x;
        double hy = halfExtents.y;
        double hz = halfExtents.z;
        double maxRadius = Math.sqrt(hx * hx + hy * hy + hz * hz);
        AABB searchBox = new AABB(
            center.x - maxRadius, center.y - maxRadius, center.z - maxRadius,
            center.x + maxRadius, center.y + maxRadius, center.z + maxRadius
        );
        
        int minX = (int) Math.floor(searchBox.minX);
        int minY = (int) Math.floor(searchBox.minY);
        int minZ = (int) Math.floor(searchBox.minZ);
        int maxX = (int) Math.ceil(searchBox.maxX);
        int maxY = (int) Math.ceil(searchBox.maxY);
        int maxZ = (int) Math.ceil(searchBox.maxZ);
        
        CollisionContext ctx = CollisionContext.of(player);
        
        // 遍历所有可能碰撞的方块
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (state.isAir()) continue;
                    
                    VoxelShape shape = state.getCollisionShape(level, pos, ctx);
                    if (shape.isEmpty()) continue;
                    
                    AABB blockAABB = shape.bounds().move(pos);
                    
                    // 执行 OBB-AABB 分离轴定理检测
                    if (obbIntersectsAABB(center, axisX, axisY, axisZ, halfExtents, blockAABB)) {
                        return true;
                    }
                }
            }
        }
        
        return false;
    }
    
    /**
     * OBB-AABB 分离轴定理（SAT）碰撞检测
     * 需要测试 15 个分离轴：
     * - AABB 的 3 个轴 (1,0,0), (0,1,0), (0,0,1)
     * - OBB 的 3 个轴
     * - 9 个叉乘轴
     */
    private static boolean obbIntersectsAABB(Vec3 obbCenter, Vec3 obbAxisX, Vec3 obbAxisY, Vec3 obbAxisZ,
                                            Vec3 obbHalfExtents, AABB aabb) {
        // AABB 中心和半长度
        Vec3 aabbCenter = new Vec3(
            (aabb.minX + aabb.maxX) * 0.5,
            (aabb.minY + aabb.maxY) * 0.5,
            (aabb.minZ + aabb.maxZ) * 0.5
        );
        Vec3 aabbHalfExtents = new Vec3(
            (aabb.maxX - aabb.minX) * 0.5,
            (aabb.maxY - aabb.minY) * 0.5,
            (aabb.maxZ - aabb.minZ) * 0.5
        );
        
        // 两个中心之间的向量
        Vec3 t = aabbCenter.subtract(obbCenter);
        
        // AABB 的三个轴向量
        Vec3 aabbAxisX = new Vec3(1, 0, 0);
        Vec3 aabbAxisY = new Vec3(0, 1, 0);
        Vec3 aabbAxisZ = new Vec3(0, 0, 1);
        
        // 测试 AABB 的 3 个轴
        if (!testAxis(t, aabbAxisX, obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        if (!testAxis(t, aabbAxisY, obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        if (!testAxis(t, aabbAxisZ, obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        
        // 测试 OBB 的 3 个轴
        if (!testAxis(t, obbAxisX, obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        if (!testAxis(t, obbAxisY, obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        if (!testAxis(t, obbAxisZ, obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        
        // 测试 9 个叉乘轴
        if (!testAxis(t, cross(aabbAxisX, obbAxisX), obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        if (!testAxis(t, cross(aabbAxisX, obbAxisY), obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        if (!testAxis(t, cross(aabbAxisX, obbAxisZ), obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        if (!testAxis(t, cross(aabbAxisY, obbAxisX), obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        if (!testAxis(t, cross(aabbAxisY, obbAxisY), obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        if (!testAxis(t, cross(aabbAxisY, obbAxisZ), obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        if (!testAxis(t, cross(aabbAxisZ, obbAxisX), obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        if (!testAxis(t, cross(aabbAxisZ, obbAxisY), obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        if (!testAxis(t, cross(aabbAxisZ, obbAxisZ), obbAxisX, obbAxisY, obbAxisZ, obbHalfExtents, aabbHalfExtents)) return false;
        
        // 所有轴都没有分离，发生碰撞
        return true;
    }
    
    /**
     * 测试单个分离轴
     */
    private static boolean testAxis(Vec3 t, Vec3 axis, Vec3 obbAxisX, Vec3 obbAxisY, Vec3 obbAxisZ,
                                   Vec3 obbHalfExtents, Vec3 aabbHalfExtents) {
        double axisLength = axis.length();
        if (axisLength < 0.0001) return true; // 退化轴，跳过
        
        Vec3 normalizedAxis = axis.scale(1.0 / axisLength);
        
        // OBB 在轴上的投影半径
        double rOBB = Math.abs(obbHalfExtents.x * normalizedAxis.dot(obbAxisX)) +
                      Math.abs(obbHalfExtents.y * normalizedAxis.dot(obbAxisY)) +
                      Math.abs(obbHalfExtents.z * normalizedAxis.dot(obbAxisZ));
        
        // AABB 在轴上的投影半径（AABB 轴是单位向量）
        double rAABB = Math.abs(aabbHalfExtents.x * Math.abs(normalizedAxis.x)) +
                       Math.abs(aabbHalfExtents.y * Math.abs(normalizedAxis.y)) +
                       Math.abs(aabbHalfExtents.z * Math.abs(normalizedAxis.z));
        
        // 中心距离在轴上的投影
        double distance = Math.abs(t.dot(normalizedAxis));
        
        // 如果距离大于两个半径之和，则在此轴上分离
        return distance <= rOBB + rAABB;
    }
    
    /**
     * 向量叉乘
     */
    private static Vec3 cross(Vec3 a, Vec3 b) {
        return new Vec3(
            a.y * b.z - a.z * b.y,
            a.z * b.x - a.x * b.z,
            a.x * b.y - a.y * b.x
        );
    }
    
    /**
     * 根据玩家的姿态角度计算 OBB
     * @param player 玩家
     * @param pitch 俯仰角（度）
     * @param yaw 偏航角（度）
     * @param roll 翻滚角（度）
     * @return OBB 数据 [centerX, centerY, centerZ, axisX.x, axisX.y, axisX.z, ...]
     */
    public static OBBData calculatePlayerOBB(LocalPlayer player, float pitch, float yaw, float roll) {
        Vec3 center = player.position().add(0, player.getBbHeight() * 0.5, 0);
        
        // 使用玩家当前实际碰撞箱尺寸，与动态 AABB 保持一致
        double width = player.getBbWidth();
        double height = player.getBbHeight();
        double depth = 0.6;
        
        Vec3 halfExtents = new Vec3(width * 0.5, height * 0.5, depth * 0.5);
        
        // 将角度转换为弧度
        double pitchRad = Math.toRadians(pitch);
        double yawRad = Math.toRadians(yaw);
        double rollRad = Math.toRadians(roll);
        
        // 计算旋转矩阵的三个轴向量
        // 使用 YXZ 欧拉角顺序（Yaw -> Pitch -> Roll）
        double cosPitch = Math.cos(pitchRad);
        double sinPitch = Math.sin(pitchRad);
        double cosYaw = Math.cos(yawRad);
        double sinYaw = Math.sin(yawRad);
        double cosRoll = Math.cos(rollRad);
        double sinRoll = Math.sin(rollRad);
        
        // X 轴（右方向）
        Vec3 axisX = new Vec3(
            cosYaw * cosRoll + sinYaw * sinPitch * sinRoll,
            cosPitch * sinRoll,
            -sinYaw * cosRoll + cosYaw * sinPitch * sinRoll
        ).normalize();
        
        // Y 轴（上方向）
        Vec3 axisY = new Vec3(
            -cosYaw * sinRoll + sinYaw * sinPitch * cosRoll,
            cosPitch * cosRoll,
            sinYaw * sinRoll + cosYaw * sinPitch * cosRoll
        ).normalize();
        
        // Z 轴（前方向）
        Vec3 axisZ = new Vec3(
            sinYaw * cosPitch,
            -sinPitch,
            cosYaw * cosPitch
        ).normalize();
        
        return new OBBData(center, axisX, axisY, axisZ, halfExtents);
    }
    
    /**
     * OBB 数据结构
     */
    public static class OBBData {
        public final Vec3 center;
        public final Vec3 axisX;
        public final Vec3 axisY;
        public final Vec3 axisZ;
        public final Vec3 halfExtents;
        
        public OBBData(Vec3 center, Vec3 axisX, Vec3 axisY, Vec3 axisZ, Vec3 halfExtents) {
            this.center = center;
            this.axisX = axisX;
            this.axisY = axisY;
            this.axisZ = axisZ;
            this.halfExtents = halfExtents;
        }
    }
}
