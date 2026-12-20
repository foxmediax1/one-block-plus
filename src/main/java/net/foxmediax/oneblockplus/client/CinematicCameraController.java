
package net.foxmediax.oneblockplus.client;

import net.foxmediax.oneblockplus.mixin.CameraAccessor;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3fc;

import java.util.List;
import java.util.Objects;

public final class CinematicCameraController {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static volatile List<Keyframe> keyframes =
            List.of();

    private static volatile long startTimeNanos;

    private CinematicCameraController() {
    }

    /**
     * Одна контрольная точка маршрута камеры.
     */
    public record Keyframe(
            Vec3 position,
            Vec3 lookAt,
            int durationTicks
    ) {

        public Keyframe {

            Objects.requireNonNull(position);
            Objects.requireNonNull(lookAt);

            if (durationTicks < 0) {

                throw new IllegalArgumentException(
                        "Camera keyframe duration cannot be negative."
                );
            }
        }
    }

    private record CameraPose(
            Vec3 position,
            Vec3 lookAt
    ) {
    }

    /**
     * Запускает заданную последовательность движения камеры.
     */
    public static void play(
            List<Keyframe> path
    ) {

        Objects.requireNonNull(path);

        if (path.size() < 2) {

            throw new IllegalArgumentException(
                    "A camera path must contain at least two keyframes."
            );
        }

        if (path.get(0).durationTicks() != 0) {

            throw new IllegalArgumentException(
                    "The first camera keyframe must have zero duration."
            );
        }

        for (int i = 1; i < path.size(); i++) {

            if (path.get(i).durationTicks() <= 0) {

                throw new IllegalArgumentException(
                        "Every camera path segment must have positive duration."
                );
            }
        }

        keyframes = List.copyOf(path);

        startTimeNanos = System.nanoTime();
    }

    /**
     * Демонстрационный маршрут.
     */
    public static void playDemo(
            Minecraft client
    ) {

        if (client.player == null
                || client.level == null) {

            return;
        }

        Camera camera =
                client.gameRenderer.getMainCamera();

        Vec3 initialPosition =
                camera.position();

        Vector3fc forward =
                camera.forwardVector();

        Vec3 lookDirection = new Vec3(
                forward.x(),
                forward.y(),
                forward.z()
        );

        if (lookDirection.lengthSqr() < 0.000001D) {

            lookDirection = new Vec3(
                    0.0D,
                    0.0D,
                    1.0D
            );

        } else {

            lookDirection = lookDirection.normalize();
        }

        Vec3 initialLookAt =
                initialPosition.add(
                        lookDirection.scale(12.0D)
                );

        Vec3 focus =
                client.player.position().add(
                        0.0D,
                        1.0D,
                        0.0D
                );

        play(
                List.of(

                        new Keyframe(
                                initialPosition,
                                initialLookAt,
                                0
                        ),

                        new Keyframe(
                                focus.add(
                                        0.0D,
                                        3.0D,
                                        -8.0D
                                ),
                                focus,
                                40
                        ),

                        new Keyframe(
                                focus.add(
                                        8.0D,
                                        3.0D,
                                        0.0D
                                ),
                                focus,
                                40
                        ),

                        new Keyframe(
                                focus.add(
                                        0.0D,
                                        4.0D,
                                        8.0D
                                ),
                                focus,
                                40
                        ),

                        new Keyframe(
                                focus.add(
                                        -8.0D,
                                        3.0D,
                                        0.0D
                                ),
                                focus,
                                40
                        ),

                        new Keyframe(
                                initialPosition,
                                initialLookAt,
                                40
                        )
                )
        );
    }

    /**
     * Останавливает управление кинематографической камерой.
     */
    public static void stop() {

        keyframes = List.of();
    }

    public static boolean isActive() {

        return !keyframes.isEmpty();
    }

    /**
     * Синхронизирует настоящую камеру Minecraft
     * и состояние камеры рендеринга.
     */
    public static void apply(
            CameraRenderState cameraState,
            Camera camera
    ) {

        List<Keyframe> path = keyframes;

        if (path.size() < 2) {
            return;
        }

        double elapsedTicks =
                (System.nanoTime() - startTimeNanos)
                        / NANOS_PER_TICK;

        CameraPose pose = sample(
                path,
                elapsedTicks
        );

        if (pose == null) {

            stop();

            return;
        }

        Vec3 position =
                pose.position();

        Vec3 direction =
                pose.lookAt().subtract(position);

        if (direction.lengthSqr() < 0.000001D) {
            return;
        }

        direction = direction.normalize();

        /*
         * Вычисляем углы настоящей камеры Minecraft.
         */
        double horizontalLength = Math.sqrt(
                direction.x * direction.x
                        + direction.z * direction.z
        );

        float pitch = (float) -Math.toDegrees(
                Math.atan2(
                        direction.y,
                        horizontalLength
                )
        );

        float yaw = (float) Math.toDegrees(
                Math.atan2(
                        -direction.x,
                        direction.z
                )
        );

        /*
         * Сначала обновляем настоящую камеру.
         *
         * Благодаря этому остальные системы Minecraft
         * также будут получать правильную позицию.
         */
        CameraAccessor accessor =
                (CameraAccessor) (Object) camera;

        accessor.oneblockplus$setPosition(
                position
        );

        accessor.oneblockplus$setRotation(
                yaw,
                pitch,
                0.0F
        );

        /*
         * Получаем окончательные значения непосредственно
         * из настоящего объекта Camera.
         */
        Vec3 actualPosition =
                camera.position();

        BlockPos actualBlockPosition =
                camera.blockPosition();

        Quaternionf actualOrientation =
                new Quaternionf(camera.rotation());

        Matrix4f actualViewRotation =
                camera.getViewRotationMatrix(
                        new Matrix4f()
                );

        /*
         * Синхронизируем состояние рендеринга.
         */
        cameraState.pos =
                actualPosition;

        cameraState.blockPos =
                actualBlockPosition;

        cameraState.xRot =
                camera.xRot();

        cameraState.yRot =
                camera.yRot();

        cameraState.orientation.set(
                actualOrientation
        );

        cameraState.viewRotationMatrix.set(
                actualViewRotation
        );

        /*
         * Получаем актуальную область видимости
         * из той же камеры, которую использует игра.
         */
        Frustum frustum =
                camera.getCullFrustum();

        cameraState.cullFrustum =
                frustum;

        /*
         * Обновляем информацию о жидкости вокруг камеры.
         */
        cameraState.fogType =
                camera.getFluidInCamera();

        /*
         * Отключаем остаточные покачивания,
         * связанные с движением игрока.
         */
        if (cameraState.entityRenderState != null) {

            cameraState.entityRenderState.bob =
                    0.0F;

            cameraState.entityRenderState.backwardsInterpolatedWalkDistance =
                    0.0F;
        }
    }

    /**
     * Вычисляет положение камеры между ключевыми точками.
     */
    private static CameraPose sample(
            List<Keyframe> path,
            double elapsedTicks
    ) {

        double segmentStart = 0.0D;

        for (int i = 1; i < path.size(); i++) {

            Keyframe from =
                    path.get(i - 1);

            Keyframe to =
                    path.get(i);

            double segmentDuration =
                    to.durationTicks();

            double segmentEnd =
                    segmentStart + segmentDuration;

            if (elapsedTicks <= segmentEnd) {

                double progress =
                        (elapsedTicks - segmentStart)
                                / segmentDuration;

                progress = Math.clamp(
                        progress,
                        0.0D,
                        1.0D
                );

                /*
                 * Плавное начало и завершение движения.
                 */
                double easedProgress =
                        progress * progress
                                * (3.0D - 2.0D * progress);

                Vec3 position =
                        from.position().lerp(
                                to.position(),
                                easedProgress
                        );

                Vec3 lookAt =
                        from.lookAt().lerp(
                                to.lookAt(),
                                easedProgress
                        );

                return new CameraPose(
                        position,
                        lookAt
                );
            }

            segmentStart = segmentEnd;
        }

        return null;
    }
}
