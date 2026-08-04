package com.lowgravity.mixin;

import com.lowgravity.client.OBBCollision;
import com.lowgravity.client.RollController;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 注入 LivingEntity.travel()：
 * 飞行状态下移动前记录位置，移动后做 OBB 精确碰撞检测，
 * 若碰撞则回退位置并清零速度，防止穿模。
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityTravelMixin {

    @Unique
    private Vec3 lowgravity$preTravelPos;

    @Inject(method = "travel", at = @At("HEAD"))
    private void lowgravity$recordPreTravelPos(Vec3 travelVector, CallbackInfo ci) {
        if (!((Object) this instanceof LocalPlayer player)) return;
        if (!player.isFallFlying()) return;
        if (!player.level().isClientSide) return;
        lowgravity$preTravelPos = player.position();
    }

    @Inject(method = "travel", at = @At("RETURN"))
    private void lowgravity$obbCollisionCheck(Vec3 travelVector, CallbackInfo ci) {
        if (!((Object) this instanceof LocalPlayer player)) return;
        if (!player.isFallFlying()) return;
        if (!player.level().isClientSide) return;
        if (lowgravity$preTravelPos == null) return;

        float pitch = player.getXRot();
        float yaw   = player.getYRot();
        float roll  = RollController.getRoll();

        OBBCollision.OBBData obb = OBBCollision.calculatePlayerOBB(player, pitch, yaw, roll);
        Level level = player.level();

        if (OBBCollision.checkOBBCollision(
                obb.center, obb.axisX, obb.axisY, obb.axisZ,
                obb.halfExtents, level, player)) {
            // 移动后与方块相交：回退到移动前位置并清零速度
            player.setPos(lowgravity$preTravelPos);
            player.setDeltaMovement(Vec3.ZERO);
        }
    }
}
