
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

    /*
     * Исходная настройка покачивания камеры.
     */
    private static boolean previousViewBobbing;
    private static boolean viewBobbingCaptured;

    private static double eyeHeight;

    private CinematicCameraController() {
    }

    /**
     * Контрольная точка маршрута.
     *
     * position — координаты камеры.
     * lookAt — направление взгляда через целевую точку.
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

    private record CameraPose(
            Vec3 position,
            Vec3 lookAt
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
         * Сохраняем настройку покачивания камеры.
         */
        previousViewBobbing =
                client.options.bobView().get();

        viewBobbingCaptured = true;

        /*
         * Отключаем покачивание на время катсцены.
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
         * Переключаемся на вид от первого лица.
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
         * Маршрут движения продолжительностью 10 секунд.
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
         * Переводим настоящего серверного игрока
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
         * Ждём подтверждения смены игрового режима.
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

        CameraPose pose =
                sample(
                        keyframes,
                        elapsedTicks
                );

        /*
         * Если маршрут завершён,
         * возвращаем игрока в исходный режим.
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

        applyPose(
                client,
                client.player,
                pose
        );
    }

    /**
     * Перемещает клиента и серверного игрока
     * в одну и ту же точку маршрута.
     */
    private static void applyPose(
            Minecraft client,
            net.minecraft.client.player.LocalPlayer player,
            CameraPose pose
    ) {

        Vec3 position =
                pose.position();

        Vec3 direction =
                pose.lookAt().subtract(position);

        if (direction.lengthSqr() < 0.000001D) {
            return;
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

        double feetY =
                position.y - eyeHeight;

        /*
         * Обновляем клиентского игрока.
         * Его камера автоматически следует за ним.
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
         * Синхронизируем положение серверной сущности.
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
     * Плавная интерполяция между точками маршрута.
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
                 * Плавное ускорение и замедление.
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

    /**
     * Преобразует контрольную точку маршрута
     * в состояние камеры.
     */
    private static CameraPose toPose(
            Keyframe keyframe
    ) {

        return new CameraPose(
                keyframe.position(),
                keyframe.lookAt()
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

        Vec3 direction =
                finalPose.lookAt().subtract(position);

        if (direction.lengthSqr() < 0.000001D) {

            direction =
                    new Vec3(
                            0.0D,
                            0.0D,
                            1.0D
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
         * Восстанавливаем исходные настройки камеры.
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

        /*
         * Восстанавливаем покачивание камеры.
         */
        if (viewBobbingCaptured) {

            client.options.bobView().set(
                    previousViewBobbing
            );

            viewBobbingCaptured = false;
        }

        /*
         * Восстанавливаем исходный вид камеры.
         */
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

        Vec3 position =
                client.player.getEyePosition();

        Vec3 direction =
                client.player.getViewVector(1.0F);

        CameraPose currentPose =
                new CameraPose(
                        position,
                        position.add(
                                direction.scale(12.0D)
                        )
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
