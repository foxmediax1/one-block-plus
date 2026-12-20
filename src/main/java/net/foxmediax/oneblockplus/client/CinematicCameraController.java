
package net.foxmediax.oneblockplus.client;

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

    private static final float WORLD_UP_X = 0.0F;
    private static final float WORLD_UP_Y = 1.0F;
    private static final float WORLD_UP_Z = 0.0F;

    private static volatile List<Keyframe> keyframes =
            List.of();

    private static volatile long startTimeNanos;

    private CinematicCameraController() {
    }

    /**
     * Одна контрольная точка маршрута камеры.
     *
     * durationTicks — время движения от предыдущей точки.
     * Для первой точки durationTicks должен быть равен 0.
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
     * Демонстрационный маршрут для проверки камеры.
     *
     * Игрок остаётся на своей исходной позиции.
     */
    public static void playDemo(
            Minecraft client
    ) {

        if (client.player == null
                || client.level == null) {

            return;
        }

        var camera =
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

                        /*
                         * Начальная позиция.
                         */
                        new Keyframe(
                                initialPosition,
                                initialLookAt,
                                0
                        ),

                        /*
                         * Камера отлетает назад и вверх.
                         */
                        new Keyframe(
                                focus.add(
                                        0.0D,
                                        3.0D,
                                        -8.0D
                                ),
                                focus,
                                40
                        ),

                        /*
                         * Первый поворот вокруг игрока.
                         */
                        new Keyframe(
                                focus.add(
                                        8.0D,
                                        3.0D,
                                        0.0D
                                ),
                                focus,
                                40
                        ),

                        /*
                         * Камера показывает игрока с другой стороны.
                         */
                        new Keyframe(
                                focus.add(
                                        0.0D,
                                        4.0D,
                                        8.0D
                                ),
                                focus,
                                40
                        ),

                        /*
                         * Завершение кругового движения.
                         */
                        new Keyframe(
                                focus.add(
                                        -8.0D,
                                        3.0D,
                                        0.0D
                                ),
                                focus,
                                40
                        ),

                        /*
                         * Возвращение к исходной позиции.
                         */
                        new Keyframe(
                                initialPosition,
                                initialLookAt,
                                40
                        )
                )
        );
    }

    /**
     * Останавливает камеру.
     *
     * После этого игра автоматически возвращается
     * к обычной камере игрока.
     */
    public static void stop() {

        keyframes = List.of();
    }

    public static boolean isActive() {

        return !keyframes.isEmpty();
    }

    /**
     * Применяет рассчитанное положение камеры
     * к текущему состоянию кадра.
     */
    public static void apply(
            CameraRenderState cameraState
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
         * Если камера смотрит почти вертикально,
         * меняем верхний вектор, чтобы избежать
         * неопределённого вращения.
         */
        float upX = WORLD_UP_X;
        float upY = WORLD_UP_Y;
        float upZ = WORLD_UP_Z;

        if (Math.abs(direction.y) > 0.999D) {

            upX = 0.0F;
            upY = 0.0F;
            upZ = 1.0F;
        }

        /*
         * Вычисляем ориентацию камеры.
         *
         * lookAlong создаёт матрицу взгляда,
         * поэтому берём сопряжённый кватернион
         * для ориентации самой камеры.
         */
        Quaternionf orientation =
                new Quaternionf()
                        .lookAlong(
                                (float) direction.x,
                                (float) direction.y,
                                (float) direction.z,
                                upX,
                                upY,
                                upZ
                        )
                        .conjugate();

        /*
         * Матрица преобразования мирового пространства
         * относительно направления камеры.
         */
        Matrix4f viewRotation =
                new Matrix4f().rotation(
                        new Quaternionf(orientation)
                                .conjugate()
                );

        /*
         * Обновляем положение.
         */
        cameraState.pos = position;

        cameraState.blockPos =
                BlockPos.containing(
                        position.x,
                        position.y,
                        position.z
                );

        /*
         * Обновляем углы вращения.
         */
        double horizontalLength = Math.sqrt(
                direction.x * direction.x
                        + direction.z * direction.z
        );

        cameraState.xRot = (float) -Math.toDegrees(
                Math.atan2(
                        direction.y,
                        horizontalLength
                )
        );

        cameraState.yRot = (float) Math.toDegrees(
                Math.atan2(
                        -direction.x,
                        direction.z
                )
        );

        /*
         * Применяем ориентацию и матрицу.
         */
        cameraState.orientation.set(
                orientation
        );

        cameraState.viewRotationMatrix.set(
                viewRotation
        );

        /*
         * Пересоздаём область отсечения объектов,
         * чтобы она соответствовала новой камере.
         */
        if (cameraState.projectionMatrix != null) {

            Frustum frustum = new Frustum(
                    viewRotation,
                    cameraState.projectionMatrix
            );

            frustum.offsetToFullyIncludeCameraCube(8);

            frustum.prepare(
                    position.x,
                    position.y,
                    position.z
            );

            cameraState.cullFrustum = frustum;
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

            Keyframe from = path.get(i - 1);
            Keyframe to = path.get(i);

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
                 * Smoothstep:
                 * плавное начало и завершение движения.
                 */
                double easedProgress =
                        progress * progress
                                * (3.0D - 2.0D * progress);

                Vec3 position = from.position().lerp(
                        to.position(),
                        easedProgress
                );

                Vec3 lookAt = from.lookAt().lerp(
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
