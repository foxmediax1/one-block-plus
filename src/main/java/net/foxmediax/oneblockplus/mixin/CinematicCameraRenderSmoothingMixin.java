package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.client.CinematicCameraController;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Плавное движение кинематографической камеры на каждом кадре.
 *
 * Ванильная камера интерполирует позицию между предыдущим и текущим
 * тиком (20 TPS) через partialTicks. Из-за этого при движении по
 * маршруту камера дёргается. Здесь поза пересчитывается по реальному
 * времени непосредственно перед рендером кадра — движение становится
 * полностью плавным независимо от FPS и частоты тиков.
 */
@Mixin(Camera.class)
public abstract class CinematicCameraRenderSmoothingMixin {

    @Shadow
    private Entity entity;

    @Shadow
    protected abstract void setPosition(Vec3 position);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(
            method = "alignWithEntity(F)V",
            at = @At("TAIL")
    )
    private void oneblockplus$applySmoothCameraPose(
            float partialTicks,
            CallbackInfo ci
    ) {

        Entity cameraEntity = this.entity;

        if (!(cameraEntity instanceof Display.BlockDisplay)) {
            return;
        }

        CinematicCameraController.RenderPose pose =
                CinematicCameraController.sampleRenderPose(
                        cameraEntity
                );

        if (pose == null) {
            return;
        }

        this.setPosition(pose.position());
        this.setRotation(pose.yaw(), pose.pitch());
    }
}
