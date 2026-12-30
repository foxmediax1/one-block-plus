package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Minecraft;

import net.minecraft.world.entity.Display;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.Heightmap;

import net.foxmediax.oneblockplus.client.CinematicCameraController;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicCameraController.class)
public abstract class CinematicCameraFocusMixin {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static final double FOCUS_START_TICK =
            3440.0D;

    private static final double FOCUS_END_TICK =
            4980.0D;

    private static final double BLEND_TICKS =
            55.0D;

    private static long sceneStartNanos;

    private static int trackedCameraId = -1;

    private static Vec3 transitionStartPosition;

    private CinematicCameraFocusMixin() {
    }

    @Inject(
            method = "tick(Lnet/minecraft/client/Minecraft;)V",
            at = @At("TAIL")
    )
    private static void oneblockplus$focusBedrockCamera(
            Minecraft client,
            CallbackInfo ci
    ) {

        if (!CinematicCameraController.isActive()
                || client.level == null
                || !client.level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            reset();

            return;
        }

        if (!(client.getCameraEntity()
                instanceof Display.BlockDisplay camera)) {

            return;
        }

        int entityId =
                camera.getId();

        if (trackedCameraId != entityId) {

            trackedCameraId = entityId;

            sceneStartNanos =
                    System.nanoTime();

            transitionStartPosition = null;
        }

        double elapsedTicks =
                (System.nanoTime() - sceneStartNanos)
                        / NANOS_PER_TICK;

        if (elapsedTicks < FOCUS_START_TICK
                || elapsedTicks > FOCUS_END_TICK) {

            return;
        }

        int surfaceY =
                client.level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        -18,
                        0
                );

        /*
         * Камера находится рядом с бедроком,
         * но не пересекает его траекторию.
         */
        Vec3 focusPosition =
                new Vec3(
                        -1.5D,
                        surfaceY + 16.0D,
                        -19.5D
                );

        /*
         * Переход к новой позиции плавный.
         */
        if (transitionStartPosition == null) {

            transitionStartPosition =
                    camera.position();
        }

        double blendProgress =
                Math.clamp(
                        (elapsedTicks - FOCUS_START_TICK)
                                / BLEND_TICKS,
                        0.0D,
                        1.0D
                );

        Vec3 cameraPosition;

        if (blendProgress < 1.0D) {

            cameraPosition =
                    transitionStartPosition.lerp(
                            focusPosition,
                            smoothStep(blendProgress)
                    );

        } else {

            cameraPosition =
                    focusPosition;
        }

        /*
         * Высота бедрока изменяется в зависимости
         * от текущего этапа сцены.
         */
        double targetY =
                calculateBedrockTargetY(
                        elapsedTicks,
                        surfaceY
                );

        Vec3 target =
                new Vec3(
                        -17.5D,
                        targetY,
                        0.5D
                );

        Vec3 direction =
                target.subtract(
                        cameraPosition
                );

        double horizontalLength =
                Math.sqrt(
                        direction.x * direction.x
                                + direction.z * direction.z
                );

        float yaw =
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

        camera.setPos(
                cameraPosition
        );

        camera.setYRot(yaw);
        camera.setXRot(pitch);

        camera.yRotO = yaw;
        camera.xRotO = pitch;
    }

    /**
     * Рассчитывает высоту цели камеры:
     *
     * - сначала высокая точка схождения;
     * - затем падающая сфера;
     * - затем лежащая сфера;
     * - затем подъём и повторный удар.
     */
    private static double calculateBedrockTargetY(
            double elapsedTicks,
            int surfaceY
    ) {

        double baseY =
                surfaceY + 2.0D;

        /*
         * Конец схождения эндерменов:
         * 3500 + 110 + 48 = 3658.
         */
        if (elapsedTicks < 3658.0D) {

            return surfaceY + 54.0D;
        }

        /*
         * Первое падение бедрокового шара.
         */
        if (elapsedTicks < 3758.0D) {

            double progress =
                    smoothStep(
                            (elapsedTicks - 3658.0D) / 100.0D
                    );

            return baseY
                    + 52.0D * (1.0D - progress);
        }

        /*
         * Шар лежит на поверхности.
         */
        if (elapsedTicks < 4600.0D) {

            return baseY;
        }

        /*
         * Повторный удар:
         * 30 тиков подъём, 30 тиков падение.
         */
        if (elapsedTicks < 4660.0D) {

            double progress =
                    (elapsedTicks - 4600.0D) / 60.0D;

            if (progress <= 0.5D) {

                double rise =
                        smoothStep(progress * 2.0D);

                return baseY + 14.0D * rise;
            }

            double fall =
                    smoothStep(
                            (progress - 0.5D) * 2.0D
                    );

            return baseY + 14.0D
                    - 14.0D * fall;
        }

        return baseY;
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

    private static void reset() {

        sceneStartNanos = 0L;

        trackedCameraId = -1;

        transitionStartPosition = null;
    }
}