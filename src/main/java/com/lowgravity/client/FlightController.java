package com.lowgravity.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 控制器，用于检测玩家是否应该进入飞行模式
 */
public class FlightController {
    private static long lastOnGroundTime = 0;
    private static boolean shouldFly = false;
    private static final long THRESHOLD_TICKS = 6; // 0.3秒 = 6 ticks (20 ticks/sec)

    /**
     * 检查玩家脚下是否有可支撑的方块。
     * 使用玩家 AABB 向下扩展一个微小距离，检测是否与脚下方块碰撞箱相交，
     * 以处理玩家潜行到方块边缘时 onGround() 为 false 的情况。
     */
    private static boolean hasBlockUnderFeet(LocalPlayer player, Level level) {
        // 横向缩小到接近中心点（0.2），只检测玩家正下方的核心区域，
        // 避免在坐垫等小方块上移动到边缘时误判为无支撑
        AABB feet = player.getBoundingBox().deflate(0.2, 0, 0.2).move(0, -0.1, 0);
        // 取脚底中心一格以及周围可能的方块坐标
        double footY = player.getY() - 0.001;
        double minX = feet.minX;
        double minZ = feet.minZ;
        double maxX = feet.maxX;
        double maxZ = feet.maxZ;

        int x0 = (int) Math.floor(minX);
        int x1 = (int) Math.floor(maxX);
        int y  = (int) Math.floor(footY);
        int z0 = (int) Math.floor(minZ);
        int z1 = (int) Math.floor(maxZ);

        CollisionContext ctx = CollisionContext.of(player);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                BlockPos pos = new BlockPos(x, y, z);
                BlockState state = level.getBlockState(pos);
                if (state.isAir()) continue;
                // 获取方块碰撞形状，判断是否与脚底区域相交
                VoxelShape shape = state.getCollisionShape(level, pos, ctx);
                if (shape.isEmpty()) continue;
                AABB blockBounds = shape.bounds().move(pos);
                if (feet.intersects(blockBounds)) {
                    return true;
                }
            }
        }
        return false;
    }
    
    /**
     * 检查玩家是否应该进入飞行模式
     * 条件：
     * 1. 主世界高度 > 8000，或者在太空维度 (rocketnautics:deep_space)
     * 2. 不站在方块上超过 0.3 秒
     * 3. 没有骑乘任何实体（坐垫、矿车等）
     */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        
        if (player == null) {
            shouldFly = false;
            return;
        }
        
        // 玩家正在骑乘实体（坐垫、船、矿车等），不触发飞行模式
        if (player.isPassenger()) {
            shouldFly = false;
            lastOnGroundTime = 0;
            return;
        }
        
        Level level = player.level();
        
        // 检查是否在主世界高于8000或在太空维度
        boolean inValidDimension = false;
        
        if (level.dimension() == Level.OVERWORLD && player.getY() > 8000) {
            inValidDimension = true;
        } else if (level.dimension().location().equals(
                net.minecraft.resources.ResourceLocation.parse("rocketnautics:deep_space"))) {
            inValidDimension = true;
        }
        
        if (!inValidDimension) {
            shouldFly = false;
            lastOnGroundTime = 0;
            return;
        }
        
        // 检查玩家是否在地面上：
        // onGround() 处理正常站立；hasBlockUnderFeet() 处理潜行到方块边缘的边界情况
        if (player.onGround() || hasBlockUnderFeet(player, level)) {
            lastOnGroundTime = level.getGameTime();
            shouldFly = false;
        } else {
            // 玩家不在地面上，检查时间
            long currentTime = level.getGameTime();
            // 若从未记录过落地时间（如进入维度时就在空中），以当前时间为基准，
            // 避免 lastOnGroundTime=0 导致飞行永远无法触发
            if (lastOnGroundTime == 0) {
                lastOnGroundTime = currentTime;
            }
            long timeSinceLastGround = currentTime - lastOnGroundTime;
            
            if (timeSinceLastGround >= THRESHOLD_TICKS) {
                shouldFly = true;
            }
        }
    }
    
    /**
     * 返回是否应该激活飞行模式
     */
    public static boolean shouldActivateFlight() {
        return shouldFly;
    }
    
    /**
     * 重置状态
     */
    public static void reset() {
        shouldFly = false;
        lastOnGroundTime = 0;
    }
}
