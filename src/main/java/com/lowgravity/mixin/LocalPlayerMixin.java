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
        
        // 如果满足条件，设置玩家为飞行状态
        if (FlightController.shouldActivateFlight() && !player.isFallFlying()) {
            // 触发鞘翅飞行状态
            player.startFallFlying();
        }
    }
}
