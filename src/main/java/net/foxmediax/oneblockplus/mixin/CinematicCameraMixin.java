
package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.CinematicCameraController;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.state.GameRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

import org.joml.Matrix4fc;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public abstract class CinematicCameraMixin {

    /**
     * Изменяем состояние камеры перед отрисовкой мира.
     */
    @Inject(
            method = "renderLevel",
            at = @At("HEAD")
    )
    private void oneblockplus$applyCinematicCamera(
            DeltaTracker deltaTracker,
            CallbackInfo ci
    ) {

        GameRenderer renderer =
                (GameRenderer) (Object) this;

        GameRenderState renderState =
                renderer.getGameRenderState();

        if (renderState == null
                || renderState.levelRenderState == null) {

            return;
        }

        CameraRenderState cameraState =
                renderState.levelRenderState.cameraRenderState;

        CinematicCameraController.apply(
                cameraState
        );
    }

    /**
     * Скрываем руку игрока во время движения камеры.
     */
    @Inject(
            method = "renderItemInHand",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oneblockplus$hideHandDuringCinematic(
            CameraRenderState cameraState,
            float deltaPartialTick,
            Matrix4fc modelViewMatrix,
            CallbackInfo ci
    ) {

        if (CinematicCameraController.isActive()) {
            ci.cancel();
        }
    }
}
