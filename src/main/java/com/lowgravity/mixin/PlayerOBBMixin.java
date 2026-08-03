package com.lowgravity.mixin;

import com.lowgravity.client.OBBCollision;
import com.lowgravity.client.RollController;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 修改玩家在飞行（鞘翅）姿态下的碰撞箱：
 * 将 AABB 扩展为能完全包裹旋转后 OBB 的最小 AABB，
 * 同时提供 OBB 精确碰撞检测供移动层使用。
 */
@Mixin(LocalPlayer.class)
public abstract class PlayerOBBMixin {

    /**
     * 在飞行姿态下，根据当前 roll 角度动态调整碰撞箱尺寸，
     * 使其恰好能包裹旋转后的玩家身体 OBB。
     */
    @Inject(method = "getDimensions", at = @At("RETURN"), cancellable = true)
    private void modifyFlyingDimensions(Pose pose, CallbackInfoReturnable<EntityDimensions> cir) {
        if (pose != Pose.FALL_FLYING) return;

        float roll = RollController.getRoll();
        float rollRad = (float) Math.toRadians(roll);

        // 玩家原始尺寸
        float bodyWidth  = 0.6f;
        float bodyHeight = 1.8f;

        // 旋转后的投影尺寸（roll 角旋转影响 AABB 宽高包围）
        float projWidth  = Math.abs(bodyWidth  * (float) Math.cos(rollRad))
                         + Math.abs(bodyHeight * (float) Math.sin(rollRad));
        float projHeight = Math.abs(bodyWidth  * (float) Math.sin(rollRad))
                         + Math.abs(bodyHeight * (float) Math.cos(rollRad));

        // 加一点余量，防止浮点误差导致卡边
        projWidth  += 0.02f;
        projHeight += 0.02f;

        cir.setReturnValue(EntityDimensions.scalable(projWidth, projHeight));
    }

    /**
     * 在飞行状态下，每次移动前用 OBB 做精确碰撞预判：
     * 如果 OBB 与方块相交，则清除速度阻止穿模。
     */
    @Inject(method = "travel", at = @At("HEAD"))
    private void obbCollisionCheck(Vec3 travelVector, CallbackInfo ci) {
        LocalPlayer player = (LocalPlayer) (Object) this;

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
            // OBB 检测到碰撞，清除速度防止穿模
            player.setDeltaMovement(Vec3.ZERO);
        }
    }
}
