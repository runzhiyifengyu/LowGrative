package com.lowgravity.mixin;

import com.lowgravity.client.OBBRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 注入到 LevelRenderer 渲染层
 * 在 F3+B 调试模式下渲染玩家飞行时的 OBB 碰撞箱
 */
@Mixin(LevelRenderer.class)
public class LevelRendererMixin {

    @Shadow
    @Final
    private Minecraft minecraft;

    /**
     * 在渲染世界后追加 OBB 渲染
     */
    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void renderOBBDebug(DeltaTracker deltaTracker,
                                boolean renderBlockOutline,
                                Camera camera,
                                GameRenderer gameRenderer,
                                LightTexture lightTexture,
                                Matrix4f projectionMatrix,
                                Matrix4f modelViewMatrix,
                                CallbackInfo ci) {
        // 只在调试模式下渲染
        if (!minecraft.getEntityRenderDispatcher().shouldRenderHitBoxes()) return;

        LocalPlayer player = minecraft.player;
        if (player == null || !player.isFallFlying()) return;

        Vec3 cameraPos = camera.getPosition();
        MultiBufferSource.BufferSource bufferSource = minecraft.renderBuffers().bufferSource();

        OBBRenderer.renderOBB(new PoseStack(), bufferSource, player, cameraPos);
        bufferSource.endBatch();
    }
}
