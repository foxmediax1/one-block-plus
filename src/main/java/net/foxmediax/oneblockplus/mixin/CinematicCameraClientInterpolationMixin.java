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
public abstract class CinematicCameraClientInterpolationMixin {

    @Shadow
    private static volatile List<CinematicCameraController.Keyframe> clientKeyframes;

    @Shadow
    private static volatile long clientStartTimeNanos;

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private CinematicCameraClientInterpolationMixin() {
    }

    private record CameraSample(
            Vec3 position
    ) {
    }

    @Inject(
            method = "tick(Lnet/minecraft/client/Minecraft;)V",
            at = @At("TAIL")
    )
    private static void oneblockplus$applyPreciseClientPosition(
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

        CameraSample current =
                samplePosition(
                        path,
                        elapsedTicks
                );

        CameraSample previous =
                samplePosition(
                        path,
                        Math.max(
                                0.0D,
                                elapsedTicks - 1.0D
                        )
                );

        if (current == null || previous == null) {
            return;
        }

        /*
         * Устанавливаем предыдущую позицию явно.
         *
         * Рендерер интерполирует её к текущей позиции
         * между кадрами, а не между редкими серверными пакетами.
         */
        camera.xo =
                previous.position().x;

        camera.yo =
                previous.position().y;

        camera.zo =
                previous.position().z;

        camera.setPos(
                current.position().x,
                current.position().y,
                current.position().z
        );
    }

    /**
     * Повторяет кубическую интерполяцию Hermite
     * из основного контроллера камеры.
     */
    private static CameraSample samplePosition(
            List<CinematicCameraController.Keyframe> path,
            double elapsedTicks
    ) {

        if (path.size() < 2) {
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

                Vec3 startVelocity =
                        calculatePositionTangent(
                                path,
                                i - 1
                        );

                Vec3 endVelocity =
                        calculatePositionTangent(
                                path,
                                i
                        );

                Vec3 position =
                        hermite(
                                from.position(),
                                to.position(),
                                startVelocity.scale(duration),
                                endVelocity.scale(duration),
                                progress
                        );

                return new CameraSample(position);
            }

            segmentStart = segmentEnd;
        }

        return new CameraSample(
                path.getLast().position()
        );
    }

    /**
     * Рассчитывает временную касательную положения.
     */
    private static Vec3 calculatePositionTangent(
            List<CinematicCameraController.Keyframe> path,
            int index
    ) {

        int lastIndex =
                path.size() - 1;

        if (index <= 0) {

            double duration =
                    path.get(1).durationTicks();

            if (duration <= 0.0D) {
                return Vec3.ZERO;
            }

            return path.get(1).position()
                    .subtract(path.get(0).position())
                    .scale(1.0D / duration);
        }

        if (index >= lastIndex) {

            double duration =
                    path.get(index).durationTicks();

            if (duration <= 0.0D) {
                return Vec3.ZERO;
            }

            return path.get(index).position()
                    .subtract(path.get(index - 1).position())
                    .scale(1.0D / duration);
        }

        double previousDuration =
                path.get(index).durationTicks();

        double nextDuration =
                path.get(index + 1).durationTicks();

        double totalDuration =
                previousDuration + nextDuration;

        if (totalDuration <= 0.0D) {
            return Vec3.ZERO;
        }

        return path.get(index + 1).position()
                .subtract(path.get(index - 1).position())
                .scale(1.0D / totalDuration);
    }

    /**
     * Векторная кубическая интерполяция Hermite.
     */
    private static Vec3 hermite(
            Vec3 start,
            Vec3 end,
            Vec3 startTangent,
            Vec3 endTangent,
            double t
    ) {

        double t2 =
                t * t;

        double t3 =
                t2 * t;

        double h00 =
                2.0D * t3
                        - 3.0D * t2
                        + 1.0D;

        double h10 =
                t3
                        - 2.0D * t2
                        + t;

        double h01 =
                -2.0D * t3
                        + 3.0D * t2;

        double h11 =
                t3
                        - t2;

        return new Vec3(
                h00 * start.x
                        + h10 * startTangent.x
                        + h01 * end.x
                        + h11 * endTangent.x,

                h00 * start.y
                        + h10 * startTangent.y
                        + h01 * end.y
                        + h11 * endTangent.y,

                h00 * start.z
                        + h10 * startTangent.z
                        + h01 * end.z
                        + h11 * endTangent.z
        );
    }
}