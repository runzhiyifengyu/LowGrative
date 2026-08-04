package com.lowgravity.mixin;

import com.lowgravity.client.RollController;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 玩家模型渲染时应用 roll（翻滚）旋转。
 *
 * 原版 setupRotations 只旋转 yaw/pitch，模型始终水平；
 * 而本模组的碰撞箱（EntityDimensionsMixin / OBB）已经按 roll 旋转，
 * 导致飞行翻滚时模型从碰撞箱/方块里穿出来。
 *
 * 这里在 setupRotations 末尾追加绕视线前轴（Z）的 roll 旋转，
 * 使模型与碰撞箱对齐，消除穿模。
 *
 * 注意：若玩家同时安装了 Do a Barrel Roll，它也会在 setupRotations 里施加
 * roll，两者可能叠加。本模组将该依赖声明为 optional，仅在未安装 DBR 时
 * 本 roll 才生效（可通过移除本 mixin 关闭）。
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererRollMixin {

    @Inject(method = "setupRotations", at = @At("TAIL"))
    private void lowgravity$applyRoll(AbstractClientPlayer player, PoseStack poseStack,
                                      float ageInTicks, float rotationYaw, float partialTicks,
                                      float scale, CallbackInfo ci) {
        if (!(player instanceof LocalPlayer)) return;
        if (!player.isFallFlying()) return;

        // 渲染用插值 roll，避免模型抖动
        float roll = RollController.getInterpolatedRoll(partialTicks);
        if (roll == 0f) return;

        // 绕视线前轴（模型局部 Z）旋转。与 OBB 的 axisY 偏转方向一致：
        // 正 roll（向右移动/右倾）时模型上方向偏向 -X（右侧下沉）。
        // 推导：roll>0 时 OBB axisY = (-sinRoll, cosRoll, 0)（yaw=pitch=0），
        // 需要绕 Z 轴旋转 -roll 角度才能把 +Y 转到该方向。
        poseStack.mulPose(Axis.ZP.rotationDegrees(-roll));
    }
}
