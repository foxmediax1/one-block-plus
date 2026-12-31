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
    private static final float oneblockplus$TICK_DELTA =
            0.05F;

    @Unique
    private static final float oneblockplus$YAW_SMOOTH_TIME =
            0.30F;

    @Unique
    private static final float oneblockplus$PITCH_SMOOTH_TIME =
            0.24F;

    @Unique
    private static int oneblockplus$trackedCameraId = -1;

    @Unique
    private static boolean oneblockplus$rotationInitialized;

    @Unique
    private static float oneblockplus$smoothedYaw;

    @Unique
    private static float oneblockplus$smoothedPitch;

    @Unique
    private static float oneblockplus$yawVelocity;

    @Unique
    private static float oneblockplus$pitchVelocity;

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

            oneblockplus$yawVelocity = 0.0F;

            oneblockplus$pitchVelocity = 0.0F;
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
         * Сбрасываем состояние при смене камеры.
         */
        if (!oneblockplus$rotationInitialized
                || oneblockplus$trackedCameraId != entityId) {

            oneblockplus$trackedCameraId = entityId;

            oneblockplus$smoothedYaw =
                    camera.getYRot();

            oneblockplus$smoothedPitch =
                    camera.getXRot();

            oneblockplus$yawVelocity = 0.0F;

            oneblockplus$pitchVelocity = 0.0F;

            oneblockplus$rotationInitialized = true;

            return;
        }

        float desiredYaw =
                camera.getYRot();

        float desiredPitch =
                camera.getXRot();

        /*
         * Yaw переводится на кратчайшую дугу.
         * Это предотвращает ненужный оборот на 360 градусов.
         */
        float correctedYaw =
                oneblockplus$smoothedYaw
                        + oneblockplus$wrapDegrees(
                        desiredYaw - oneblockplus$smoothedYaw
                );

        /*
         * Плавное сглаживание горизонтального поворота.
         */
        camera.yRotO =
                oneblockplus$smoothedYaw;

        oneblockplus$smoothedYaw =
                oneblockplus$smoothDamp(
                        oneblockplus$smoothedYaw,
                        correctedYaw,
                        oneblockplus$yawVelocity,
                        oneblockplus$YAW_SMOOTH_TIME,
                        true
                );

        /*
         * Плавное сглаживание вертикального поворота.
         */
        camera.xRotO =
                oneblockplus$smoothedPitch;

        oneblockplus$smoothedPitch =
                oneblockplus$smoothDamp(
                        oneblockplus$smoothedPitch,
                        desiredPitch,
                        oneblockplus$pitchVelocity,
                        oneblockplus$PITCH_SMOOTH_TIME,
                        false
                );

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

    /**
     * Критически затухающее сглаживание.
     *
     * В отличие от фиксированного ограничения угла,
     * камера плавно замедляется при приближении к цели.
     */
    @Unique
    private static float oneblockplus$smoothDamp(
            float current,
            float target,
            float velocity,
            float smoothTime,
            boolean yaw
    ) {

        smoothTime =
                Math.max(
                        0.0001F,
                        smoothTime
                );

        float omega =
                2.0F / smoothTime;

        float x =
                omega * oneblockplus$TICK_DELTA;

        float exp =
                1.0F / (
                        1.0F
                                + x
                                + 0.48F * x * x
                                + 0.235F * x * x * x
                );

        float change =
                current - target;

        float temp =
                (velocity + omega * change)
                        * oneblockplus$TICK_DELTA;

        float newVelocity =
                (velocity - omega * temp) * exp;

        float output =
                target + (change + temp) * exp;

        /*
         * Не допускаем перелёта через целевой угол.
         */
        boolean overshooting =
                (target - current > 0.0F)
                        == (output > target);

        if (overshooting) {

            output = target;

            newVelocity = 0.0F;
        }

        if (yaw) {

            oneblockplus$yawVelocity =
                    newVelocity;

        } else {

            oneblockplus$pitchVelocity =
                    newVelocity;
        }

        return output;
    }

    @Unique
    private static float oneblockplus$wrapDegrees(
            float angle
    ) {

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