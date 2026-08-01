package com.lowgravity.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

/**
 * 控制器，用于检测玩家是否应该进入飞行模式
 */
public class FlightController {
    private static long lastOnGroundTime = 0;
    private static boolean shouldFly = false;
    private static final long THRESHOLD_TICKS = 6; // 0.3秒 = 6 ticks (20 ticks/sec)
    
    /**
     * 检查玩家是否应该进入飞行模式
     * 条件：
     * 1. 主世界高度 > 8000，或者在太空维度 (rocketnautics:deep_space)
     * 2. 不站在方块上超过 0.3 秒
     */
    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        
        if (player == null) {
            shouldFly = false;
            return;
        }
        
        // 仅在生存模式下启用，创造/旁观等模式不触发
        if (mc.gameMode == null || mc.gameMode.getPlayerMode() != GameType.SURVIVAL) {
            shouldFly = false;
            lastOnGroundTime = 0;
            return;
        }
        
        Level level = player.level();
        
        // 检查是否在主世界高于8000或在太空维度
        boolean inValidDimension = false;
        
        if (level.dimension() == Level.OVERWORLD && player.getY() > 8000) {
            inValidDimension = true;
        } else if (level.dimension().location().toString().equals("rocketnautics:deep_space")) {
            inValidDimension = true;
        }
        
        if (!inValidDimension) {
            shouldFly = false;
            lastOnGroundTime = 0;
            return;
        }
        
        // 检查玩家是否在地面上
        if (player.onGround()) {
            lastOnGroundTime = level.getGameTime();
            shouldFly = false;
        } else {
            // 玩家不在地面上，检查时间
            long currentTime = level.getGameTime();
            long timeSinceLastGround = currentTime - lastOnGroundTime;
            
            if (lastOnGroundTime > 0 && timeSinceLastGround >= THRESHOLD_TICKS) {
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
