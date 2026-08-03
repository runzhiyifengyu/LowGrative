package com.lowgravity.mixin;

import com.lowgravity.client.OBBCollision;
import com.lowgravity.client.RollController;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 注入 LivingEntity.travel()：
 * 飞行状态下每次移动前做 OBB 精确碰撞预判，碰撞则清零速度防止穿模。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityTravelMixin {

    @Inject(method = "travel", at = @At("HEAD"))
    private void obbCollisionCheck(Vec3 travelVector, CallbackInfo ci) {
        if (!((Object) this instanceof LocalPlayer player)) return;
        if (!player.isFallFlying()) return;
        if (!player.level().isClientSide) return;

        float pitch = player.getXRot();
        float yaw   = player.getYRot();
        float roll  = RollController.getRoll();

        OBBCollision.OBBData obb = OBBCollision.calculatePlayerOBB(player, pitch, yaw, roll);
        Level level = player.level();

        if (OBBCollision.checkOBBCollision(
                obb.center, obb.axisX, obb.axisY, obb.axisZ,
                obb.halfExtents, level, player)) {
            player.setDeltaMovement(Vec3.ZERO);
        }
    }
}
