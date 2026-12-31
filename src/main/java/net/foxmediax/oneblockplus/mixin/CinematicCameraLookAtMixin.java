package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Minecraft;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.client.CinematicCameraController;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(CinematicCameraController.class)
public abstract class CinematicCameraLookAtMixin {

    @Shadow
    private static volatile List<CinematicCameraController.Keyframe> clientKeyframes;

    @Shadow
    private static volatile long clientStartTimeNanos;

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    @Inject(
            method = "tick(Lnet/minecraft/client/Minecraft;)V",
            at = @At("TAIL")
    )
    private static void oneblockplus$applyRouteLookAt(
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

        List<CinematicCameraController.Keyframe> path =
                clientKeyframes;

        long startTime =
                clientStartTimeNanos;

        if (path == null
                || path.size() < 2
                || startTime <= 0L) {
            return;
        }

        double elapsedTicks =
                (System.nanoTime() - startTime)
                        / NANOS_PER_TICK;

        Vec3 focus =
                sampleFocus(path, elapsedTicks);

        if (focus == null) {
            return;
        }

        Vec3 direction =
                focus.subtract(camera.position());

        if (direction.lengthSqr() < 0.000001D) {
            return;
        }

        double horizontalLength =
                Math.sqrt(
                        direction.x * direction.x
                                + direction.z * direction.z
                );

        float desiredYaw =
                (float) Math.toDegrees(
                        Math.atan2(
                                -direction.x,
                                direction.z
                        )
                );

        float pitch =
                (float) -Math.toDegrees(
                        Math.atan2(
                                direction.y,
                                horizontalLength
                        )
                );

        pitch = Math.clamp(
                pitch,
                -89.9F,
                89.9F
        );

        /*
         * Поворачиваемся по кратчайшему пути.
         */
        float currentYaw =
                camera.getYRot();

        float yawDelta =
                wrapDegrees(
                        desiredYaw - currentYaw
                );

        float yaw =
                currentYaw + yawDelta;

        /*
         * Сохраняем предыдущий угол для интерполяции.
         */
        camera.yRotO =
                currentYaw;

        camera.xRotO =
                camera.getXRot();

        camera.setYRot(yaw);
        camera.setXRot(pitch);
    }

    /**
     * Получает целевую точку текущего участка маршрута.
     */
    private static Vec3 sampleFocus(
            List<CinematicCameraController.Keyframe> path,
            double elapsedTicks
    ) {

        if (path.isEmpty()) {
            return null;
        }

        double segmentStart = 0.0D;

        for (int i = 1; i < path.size(); i++) {

            CinematicCameraController.Keyframe from =
                    path.get(i - 1);

            CinematicCameraController.Keyframe to =
                    path.get(i);

            double duration =
                    to.durationTicks();

            if (duration <= 0.0D) {
                continue;
            }

            double segmentEnd =
                    segmentStart + duration;

            if (elapsedTicks <= segmentEnd) {

                double progress =
                        Math.clamp(
                                (elapsedTicks - segmentStart)
                                        / duration,
                                0.0D,
                                1.0D
                        );

                /*
                 * Плавная интерполяция точки взгляда.
                 */
                double eased =
                        smoothStep(progress);

                return from.lookAt().lerp(
                        to.lookAt(),
                        eased
                );
            }

            segmentStart = segmentEnd;
        }

        return path.get(
                path.size() - 1
        ).lookAt();
    }

    private static double smoothStep(double value) {

        double t =
                Math.clamp(
                        value,
                        0.0D,
                        1.0D
                );

        return t * t * (3.0D - 2.0D * t);
    }

    private static float wrapDegrees(float angle) {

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