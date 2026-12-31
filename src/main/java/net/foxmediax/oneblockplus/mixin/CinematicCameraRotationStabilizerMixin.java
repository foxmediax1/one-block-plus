package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Minecraft;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

import net.foxmediax.oneblockplus.client.CinematicCameraController;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicCameraController.class)
public abstract class CinematicCameraRotationStabilizerMixin {

    @Unique
    private static final float oneblockplus$MAX_YAW_STEP = 4.5F;

    @Unique
    private static final float oneblockplus$MAX_PITCH_STEP = 3.5F;

    @Unique
    private static int oneblockplus$trackedCameraId = -1;

    @Unique
    private static boolean oneblockplus$rotationInitialized;

    @Unique
    private static float oneblockplus$smoothedYaw;

    @Unique
    private static float oneblockplus$smoothedPitch;

    @Inject(
            method = "tick(Lnet/minecraft/client/Minecraft;)V",
            at = @At("HEAD")
    )
    private static void oneblockplus$resetWhenInactive(
            Minecraft client,
            CallbackInfo ci
    ) {

        if (!CinematicCameraController.isActive()
                || client.level == null
                || !client.level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            oneblockplus$trackedCameraId = -1;
            oneblockplus$rotationInitialized = false;
        }
    }

    @Inject(
            method = "tick(Lnet/minecraft/client/Minecraft;)V",
            at = @At("TAIL")
    )
    private static void oneblockplus$stabilizeRotation(
            Minecraft client,
            CallbackInfo ci
    ) {

        if (!CinematicCameraController.isActive()
                || client.level == null
                || !client.level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        Entity entity =
                client.getCameraEntity();

        if (!(entity instanceof Display.BlockDisplay camera)) {
            return;
        }

        int entityId =
                camera.getId();

        /*
         * Инициализируем сглаживание при смене камеры.
         */
        if (!oneblockplus$rotationInitialized
                || oneblockplus$trackedCameraId != entityId) {

            oneblockplus$trackedCameraId = entityId;

            oneblockplus$smoothedYaw =
                    camera.getYRot();

            oneblockplus$smoothedPitch =
                    camera.getXRot();

            oneblockplus$rotationInitialized = true;

            return;
        }

        float desiredYaw =
                camera.getYRot();

        float desiredPitch =
                camera.getXRot();

        /*
         * Поворот по кратчайшей дуге,
         * без разворота на 360 градусов.
         */
        float yawDifference =
                oneblockplus$wrapDegrees(
                        desiredYaw - oneblockplus$smoothedYaw
                );

        float yawStep =
                Math.clamp(
                        yawDifference,
                        -oneblockplus$MAX_YAW_STEP,
                        oneblockplus$MAX_YAW_STEP
                );

        float pitchDifference =
                desiredPitch - oneblockplus$smoothedPitch;

        float pitchStep =
                Math.clamp(
                        pitchDifference,
                        -oneblockplus$MAX_PITCH_STEP,
                        oneblockplus$MAX_PITCH_STEP
                );

        camera.yRotO =
                oneblockplus$smoothedYaw;

        camera.xRotO =
                oneblockplus$smoothedPitch;

        oneblockplus$smoothedYaw += yawStep;

        oneblockplus$smoothedPitch += pitchStep;

        oneblockplus$smoothedPitch =
                Math.clamp(
                        oneblockplus$smoothedPitch,
                        -89.9F,
                        89.9F
                );

        camera.setYRot(
                oneblockplus$smoothedYaw
        );

        camera.setXRot(
                oneblockplus$smoothedPitch
        );
    }

    @Unique
    private static float oneblockplus$wrapDegrees(float angle) {

        angle %= 360.0F;

        if (angle >= 180.0F) {
            angle -= 360.0F;
        }

        if (angle < -180.0F) {
            angle += 360.0F;
        }

        return angle;
    }
}