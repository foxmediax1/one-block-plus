
package net.foxmediax.oneblockplus.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class CinematicCameraController {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static final long SPECTATOR_TIMEOUT_NANOS =
            5_000_000_000L;

    private static List<Keyframe> keyframes =
            List.of();

    private static boolean waitingForSpectator;
    private static boolean active;

    private static long startTimeNanos;
    private static long requestTimeNanos;

    private static UUID activePlayerId;

    private static GameType previousGameType;
    private static CameraType previousCameraType;

    private static boolean previousViewBobbing;
    private static boolean viewBobbingCaptured;

    private static double eyeHeight;

    private CinematicCameraController() {
    }

    /**
     * Контрольная точка маршрута.
     *
     * position — координаты камеры.
     * lookAt — точка, на которую смотрит камера.
     * durationTicks — продолжительность перехода.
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

    /**
     * Рассчитанное состояние камеры.
     */
    private record CameraPose(
            Vec3 position,
            float yaw,
            float pitch
    ) {
    }

    /**
     * Запускает демонстрационный маршрут.
     */
    public static void playDemo(
            Minecraft client
    ) {

        if (client.player == null
                || client.level == null
                || client.gameMode == null
                || isActive()) {

            return;
        }

        /*
         * Используем локальный интегрированный сервер.
         */
        var server =
                client.getSingleplayerServer();

        if (server == null) {

            OneBlockPlus.LOGGER.warn(
                    "Cinematic camera test requires a singleplayer world."
            );

            return;
        }

        var player = client.player;

        UUID playerId =
                player.getUUID();

        /*
         * Сохраняем исходный режим игры.
         */
        previousGameType =
                client.gameMode.getPlayerMode();

        /*
         * Сохраняем исходный вид камеры.
         */
        previousCameraType =
                client.options.getCameraType();

        /*
         * Сохраняем настройку покачивания.
         */
        previousViewBobbing =
                client.options.bobView().get();

        viewBobbingCaptured = true;

        /*
         * Отключаем покачивание.
         */
        client.options.bobView().set(false);

        /*
         * Запоминаем высоту глаз игрока.
         */
        eyeHeight =
                player.getEyeHeight();

        activePlayerId =
                playerId;

        /*
         * Используем вид от первого лица.
         */
        client.options.setCameraType(
                CameraType.FIRST_PERSON
        );

        Vec3 initialPosition =
                player.getEyePosition();

        Vec3 lookDirection =
                player.getViewVector(1.0F);

        if (lookDirection.lengthSqr() < 0.000001D) {

            lookDirection = new Vec3(
                    0.0D,
                    0.0D,
                    1.0D
            );

        } else {

            lookDirection =
                    lookDirection.normalize();
        }

        Vec3 initialLookAt =
                initialPosition.add(
                        lookDirection.scale(12.0D)
                );

        Vec3 focus =
                player.position().add(
                        0.0D,
                        1.0D,
                        0.0D
                );

        /*
         * Маршрут движения продолжительностью около 10 секунд.
         */
        keyframes = List.of(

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
                 * Облёт справа.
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
                 * Облёт сзади.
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
                 * Облёт слева.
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
        );

        waitingForSpectator = true;
        active = false;

        requestTimeNanos =
                System.nanoTime();

        /*
         * Переводим серверного игрока
         * в режим наблюдателя.
         */
        server.execute(() -> {

            ServerPlayer serverPlayer =
                    server.getPlayerList().getPlayer(
                            playerId
                    );

            if (serverPlayer == null) {

                client.execute(() ->
                        cancel(client)
                );

                return;
            }

            serverPlayer.setDeltaMovement(
                    Vec3.ZERO
            );

            serverPlayer.setGameMode(
                    GameType.SPECTATOR
            );
        });

        OneBlockPlus.LOGGER.info(
                "Cinematic spectator camera test requested for {}.",
                player.getName().getString()
        );
    }

    /**
     * Обновляется каждый клиентский тик.
     */
    public static void tick(
            Minecraft client
    ) {

        if (!waitingForSpectator && !active) {
            return;
        }

        if (client.player == null
                || client.gameMode == null
                || activePlayerId == null
                || !activePlayerId.equals(
                client.player.getUUID()
        )) {

            cancel(client);
            return;
        }

        /*
         * Ждём подтверждения смены режима.
         */
        if (waitingForSpectator) {

            if (client.gameMode.getPlayerMode()
                    == GameType.SPECTATOR) {

                waitingForSpectator = false;
                active = true;

                startTimeNanos =
                        System.nanoTime();

                OneBlockPlus.LOGGER.info(
                        "Cinematic spectator camera started."
                );

            } else if (
                    System.nanoTime() - requestTimeNanos
                            > SPECTATOR_TIMEOUT_NANOS
            ) {

                OneBlockPlus.LOGGER.error(
                        "Could not switch player to spectator mode."
                );

                cancel(client);
                return;
            }
        }

        if (!active) {
            return;
        }

        double elapsedTicks =
                (System.nanoTime() - startTimeNanos)
                        / NANOS_PER_TICK;

        /*
         * Рассчитываем положение и поворот камеры.
         */
        CameraPose pose =
                sample(
                        keyframes,
                        elapsedTicks
                );

        /*
         * Завершение маршрута.
         */
        if (pose == null) {

            finish(
                    client,
                    toPose(
                            keyframes.get(
                                    keyframes.size() - 1
                            )
                    )
            );

            return;
        }

        /*
         * Перемещаем игрока вместе с камерой.
         */
        applyPose(
                client,
                client.player,
                pose
        );
    }

    /**
     * Перемещает клиента и серверного игрока.
     */
    private static void applyPose(
            Minecraft client,
            net.minecraft.client.player.LocalPlayer player,
            CameraPose pose
    ) {

        Vec3 position =
                pose.position();

        float yaw =
                pose.yaw();

        float pitch =
                pose.pitch();

        double feetY =
                position.y - eyeHeight;

        /*
         * Обновляем клиентского игрока.
         */
        player.setDeltaMovement(
                Vec3.ZERO
        );

        player.setPos(
                position.x,
                feetY,
                position.z
        );

        player.setYRot(yaw);
        player.setXRot(pitch);

        /*
         * Синхронизируем серверного игрока.
         */
        var server =
                client.getSingleplayerServer();

        UUID playerId =
                activePlayerId;

        if (server != null && playerId != null) {

            server.execute(() -> {

                ServerPlayer serverPlayer =
                        server.getPlayerList().getPlayer(
                                playerId
                        );

                if (serverPlayer == null) {
                    return;
                }

                serverPlayer.setDeltaMovement(
                        Vec3.ZERO
                );

                serverPlayer.setPos(
                        position.x,
                        feetY,
                        position.z
                );

                serverPlayer.setYRot(yaw);
                serverPlayer.setXRot(pitch);
            });
        }
    }

    /**
     * Основная интерполяция маршрута.
     *
     * Позиция рассчитывается через Catmull-Rom.
     * Повороты интерполируются отдельно.
     */
    private static CameraPose sample(
            List<Keyframe> path,
            double elapsedTicks
    ) {

        if (path.size() < 2) {
            return null;
        }

        float[] yawAngles =
                new float[path.size()];

        float[] pitchAngles =
                new float[path.size()];

        /*
         * Подготавливаем углы всех контрольных точек.
         *
         * Yaw разворачивается последовательно,
         * чтобы избежать скачков при переходе
         * через границу -180 / 180 градусов.
         */
        for (int i = 0; i < path.size(); i++) {

            CameraPose point =
                    toPose(path.get(i));

            float rawYaw =
                    point.yaw();

            pitchAngles[i] =
                    point.pitch();

            if (i == 0) {

                yawAngles[i] =
                        rawYaw;

            } else {

                yawAngles[i] =
                        unwrapAngle(
                                yawAngles[i - 1],
                                rawYaw
                        );
            }
        }

        double segmentStart = 0.0D;

        for (int i = 1; i < path.size(); i++) {

            Keyframe from =
                    path.get(i - 1);

            Keyframe to =
                    path.get(i);

            double duration =
                    to.durationTicks();

            double segmentEnd =
                    segmentStart + duration;

            if (elapsedTicks <= segmentEnd) {

                double progress =
                        (elapsedTicks - segmentStart)
                                / duration;

                progress = Math.clamp(
                        progress,
                        0.0D,
                        1.0D
                );

                /*
                 * Вспомогательные точки Catmull-Rom.
                 */
                Vec3 p0 =
                        path.get(
                                Math.max(0, i - 2)
                        ).position();

                Vec3 p1 =
                        from.position();

                Vec3 p2 =
                        to.position();

                Vec3 p3 =
                        path.get(
                                Math.min(
                                        path.size() - 1,
                                        i + 1
                                )
                        ).position();

                /*
                 * Плавная траектория движения.
                 *
                 * В отличие от обычного lerp,
                 * Catmull-Rom сохраняет направление
                 * движения между соседними сегментами.
                 */
                Vec3 position =
                        catmullRom(
                                p0,
                                p1,
                                p2,
                                p3,
                                progress
                        );

                /*
                 * Плавная интерполяция поворота.
                 */
                float yaw =
                        (float) catmullRom(
                                yawAngles[Math.max(0, i - 2)],
                                yawAngles[i - 1],
                                yawAngles[i],
                                yawAngles[Math.min(
                                        path.size() - 1,
                                        i + 1
                                )],
                                progress
                        );

                float pitch =
                        (float) catmullRom(
                                pitchAngles[Math.max(0, i - 2)],
                                pitchAngles[i - 1],
                                pitchAngles[i],
                                pitchAngles[Math.min(
                                        path.size() - 1,
                                        i + 1
                                )],
                                progress
                        );

                /*
                 * Ограничиваем наклон камеры,
                 * чтобы избежать переворота.
                 */
                pitch =
                        Math.clamp(
                                pitch,
                                -89.9F,
                                89.9F
                        );

                return new CameraPose(
                        position,
                        yaw,
                        pitch
                );
            }

            segmentStart = segmentEnd;
        }

        return null;
    }

    /**
     * Catmull-Rom для трёхмерных координат.
     */
    private static Vec3 catmullRom(
            Vec3 p0,
            Vec3 p1,
            Vec3 p2,
            Vec3 p3,
            double t
    ) {

        return new Vec3(

                catmullRom(
                        p0.x,
                        p1.x,
                        p2.x,
                        p3.x,
                        t
                ),

                catmullRom(
                        p0.y,
                        p1.y,
                        p2.y,
                        p3.y,
                        t
                ),

                catmullRom(
                        p0.z,
                        p1.z,
                        p2.z,
                        p3.z,
                        t
                )
        );
    }

    /**
     * Кубическая интерполяция Catmull-Rom
     * для одного числового значения.
     */
    private static double catmullRom(
            double p0,
            double p1,
            double p2,
            double p3,
            double t
    ) {

        double t2 = t * t;
        double t3 = t2 * t;

        return 0.5D * (
                2.0D * p1

                        + (-p0 + p2) * t

                        + (2.0D * p0
                        - 5.0D * p1
                        + 4.0D * p2
                        - p3) * t2

                        + (-p0
                        + 3.0D * p1
                        - 3.0D * p2
                        + p3) * t3
        );
    }

    /**
     * Выбирает кратчайшее направление поворота.
     *
     * Например:
     * 179 градусов -> -179 градусов
     * превращается в поворот всего на 2 градуса.
     */
    private static float unwrapAngle(
            float previousAngle,
            float currentAngle
    ) {

        float difference =
                (currentAngle - previousAngle) % 360.0F;

        if (difference >= 180.0F) {

            difference -= 360.0F;
        }

        if (difference < -180.0F) {

            difference += 360.0F;
        }

        return previousAngle + difference;
    }

    /**
     * Преобразует контрольную точку
     * в положение и направление камеры.
     */
    private static CameraPose toPose(
            Keyframe keyframe
    ) {

        Vec3 direction =
                keyframe.lookAt().subtract(
                        keyframe.position()
                );

        if (direction.lengthSqr() < 0.000001D) {

            return new CameraPose(
                    keyframe.position(),
                    0.0F,
                    0.0F
            );
        }

        direction =
                direction.normalize();

        double horizontalLength =
                Math.sqrt(
                        direction.x * direction.x
                                + direction.z * direction.z
                );

        float pitch =
                (float) -Math.toDegrees(
                        Math.atan2(
                                direction.y,
                                horizontalLength
                        )
                );

        float yaw =
                (float) Math.toDegrees(
                        Math.atan2(
                                -direction.x,
                                direction.z
                        )
                );

        return new CameraPose(
                keyframe.position(),
                yaw,
                pitch
        );
    }

    /**
     * Завершает катсцену и восстанавливает
     * первоначальный режим игрока и настройки камеры.
     */
    private static void finish(
            Minecraft client,
            CameraPose finalPose
    ) {

        Vec3 position =
                finalPose.position();

        float yaw =
                finalPose.yaw();

        float pitch =
                finalPose.pitch();

        double feetY =
                position.y - eyeHeight;

        UUID playerId =
                activePlayerId;

        GameType gameTypeToRestore =
                previousGameType;

        var server =
                client.getSingleplayerServer();

        /*
         * Финальная синхронизация и возврат режима.
         */
        if (server != null && playerId != null) {

            server.execute(() -> {

                ServerPlayer serverPlayer =
                        server.getPlayerList().getPlayer(
                                playerId
                        );

                if (serverPlayer == null) {
                    return;
                }

                serverPlayer.setDeltaMovement(
                        Vec3.ZERO
                );

                serverPlayer.connection.teleport(
                        position.x,
                        feetY,
                        position.z,
                        yaw,
                        pitch
                );

                if (gameTypeToRestore != null) {

                    serverPlayer.setGameMode(
                            gameTypeToRestore
                    );
                }
            });
        }

        /*
         * Восстанавливаем пользовательские настройки.
         */
        restoreClientOptions(client);

        OneBlockPlus.LOGGER.info(
                "Cinematic spectator camera finished."
        );

        clearState();
    }

    /**
     * Восстанавливает пользовательские настройки камеры.
     */
    private static void restoreClientOptions(
            Minecraft client
    ) {

        if (viewBobbingCaptured) {

            client.options.bobView().set(
                    previousViewBobbing
            );

            viewBobbingCaptured = false;
        }

        if (previousCameraType != null) {

            client.options.setCameraType(
                    previousCameraType
            );

            previousCameraType = null;
        }
    }

    /**
     * Останавливает тест в текущей точке.
     */
    public static void cancel(
            Minecraft client
    ) {

        if (keyframes.isEmpty()
                || client.player == null) {

            restoreClientOptions(client);

            clearState();

            return;
        }

        CameraPose currentPose =
                new CameraPose(
                        client.player.getEyePosition(),
                        client.player.getYRot(),
                        client.player.getXRot()
                );

        finish(
                client,
                currentPose
        );
    }

    public static boolean isActive() {

        return active || waitingForSpectator;
    }

    /**
     * Очищает временные данные маршрута.
     */
    private static void clearState() {

        keyframes = List.of();

        waitingForSpectator = false;
        active = false;

        activePlayerId = null;

        previousGameType = null;
        previousCameraType = null;

        previousViewBobbing = false;
        viewBobbingCaptured = false;

        eyeHeight = 0.0D;

        startTimeNanos = 0L;
        requestTimeNanos = 0L;
    }
}
