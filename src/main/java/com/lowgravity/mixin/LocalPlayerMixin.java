package com.lowgravity.mixin;

import com.lowgravity.client.FlightController;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin 到 LocalPlayer 来注入飞行逻辑
 */
@Mixin(LocalPlayer.class)
public class LocalPlayerMixin {
    
    /**
     * 在每个 tick 时检查是否应该激活飞行模式
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private void onTick(CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer) (Object) this;
        FlightController.tick();
        com.lowgravity.client.RollController.tick();
        
        // 飞行状态下碰撞箱尺寸随 roll 角变化，但仅在尺寸真正变化时才刷新，
        // 避免每 tick 调用重量级的 refreshDimensions()（会重建 AABB 并触发碰撞重检）
        if (player.isFallFlying()) {
            net.minecraft.world.entity.EntityDimensions dims =
                    player.getDimensions(player.getPose());
            if (Math.abs(player.getBbWidth() - dims.width()) > 0.001f
                    || Math.abs(player.getBbHeight() - dims.height()) > 0.001f) {
                player.refreshDimensions();
            }
        }
        
        // 如果满足条件，设置玩家为飞行状态
        if (FlightController.shouldActivateFlight() && !player.isFallFlying()) {
            // 触发鞘翅飞行状态
            player.startFallFlying();
        }
        
        // 如果玩家骑乘实体（坐垫、船等）且处于飞行状态，强制取消飞行
        if (player.isPassenger() && player.isFallFlying()) {
            player.stopFallFlying();
        }
        
        // 如果玩家在创造模式飞行状态下误触发鞘翅飞行，强制取消
        if (player.getAbilities().flying && player.isFallFlying()) {
            player.stopFallFlying();
        }
    }
}
