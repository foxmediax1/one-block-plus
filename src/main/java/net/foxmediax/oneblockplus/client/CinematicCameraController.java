
package net.foxmediax.oneblockplus.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.integrated.IntegratedServer;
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

    private static double eyeHeight;

    private CinematicCameraController() {
    }

    /**
     * Контрольная точка маршрута камеры.
     *
     * position — положение камеры (глаз игрока).
     * lookAt — точка, на которую смотрит камера.
     * durationTicks — время движения от предыдущей точки.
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
     * Запускает демонстрацию камеры.
     *
     * Игрок переходит в режим наблюдателя,
     * а его собственная позиция и поворот
     * изменяются согласно маршруту.
     */
    public static void playDemo(
            Minecraft client
    ) {

        if (client.player == null
                || client.level == null
                || isActive()) {

            return;
        }

        /*
         * Для текущего теста используем
         * встроенный сервер одиночного мира.
         */
        IntegratedServer server =
                client.getSingleplayerServer();

        if (server == null) {

            OneBlockPlus.LOGGER.warn(
                    "Cinematic camera test requires a singleplayer world."
            );

            return;
        }

        var player = client.player;

        UUID playerId = player.getUUID();

        /*
         * Запоминаем первоначальные настройки.
         */
        previousGameType =
                client.gameMode.getPlayerMode();

        previousCameraType =
                client.options.getCameraType();

        eyeHeight =
                player.getEyeHeight();

        activePlayerId =
                playerId;

        /*
         * Переключаем вид от первого лица,
         * чтобы камера находилась непосредственно
         * в точке обзора игрока.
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
         * Создаём маршрут продолжительностью 10 секунд.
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
         * Серверная сторона переводит игрока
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
     * Вызывается каждый клиентский тик.
     *
     * Движется настоящий игрок, поэтому
     * основная камера Minecraft автоматически
     * следует за ним.
     */
    public static void tick(
            Minecraft client
    ) {

        if (!waitingForSpectator && !active) {
            return;
        }

        if (client.player == null
                || activePlayerId == null
                || !activePlayerId.equals(
                client.player.getUUID()
        )) {

            cancel(client);

            return;
        }

        /*
         * Ждём подтверждения от сервера,
         * что игрок действительно перешёл
         * в режим наблюдателя.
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
         * применяем последнюю точку и возвращаем
         * первоначальный режим игры.
         */
        if (pose == null) {

            CameraPose lastPose =
                    keyframes.get(
                            keyframes.size() - 1
                    );

            applyPose(
                    client.player,
                    lastPose
            );

            finish(
                    client,
                    lastPose
            );

            return;
        }

        applyPose(
                client.player,
                pose
        );
    }

    /**
     * Перемещает самого игрока.
     *
     * Поскольку игрок находится в режиме
     * наблюдателя, камера следует за его позицией
     * без столкновений с блоками.
     */
    private static void applyPose(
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

        /*
         * Координата маршрута задаёт положение глаз.
         * Для сущности игрока переводим её в координату ног.
         */
        double playerY =
                position.y - eyeHeight;

        /*
         * Сбрасываем остаточную скорость.
         */
        player.setDeltaMovement(
                Vec3.ZERO
        );

        /*
         * Перемещаем самого игрока.
         */
        player.setPos(
                position.x,
                playerY,
                position.z
        );

        /*
         * Изменяем направление взгляда игрока.
         */
        player.setRot(
                yaw,
                pitch
        );
    }

    /**
     * Интерполяция между контрольными точками.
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
     * Завершает катсцену и восстанавливает
     * первоначальный режим игрока.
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
                    new Vec3(0.0D, 0.0D, 1.0D);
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

        Vec3 finalPlayerPosition =
                new Vec3(
                        position.x,
                        position.y - eyeHeight,
                        position.z
                );

        UUID playerId =
                activePlayerId;

        GameType gameTypeToRestore =
                previousGameType;

        CameraType cameraTypeToRestore =
                previousCameraType;

        IntegratedServer server =
                client.getSingleplayerServer();

        /*
         * Финальная синхронизация позиции с сервером.
         */
        if (server != null) {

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
                        finalPlayerPosition.x,
                        finalPlayerPosition.y,
                        finalPlayerPosition.z,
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
         * Восстанавливаем камеру клиента.
         */
        if (cameraTypeToRestore != null) {

            client.options.setCameraType(
                    cameraTypeToRestore
            );
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic spectator camera finished."
        );

        clearState();
    }

    /**
     * Отменяет демонстрацию.
     */
    public static void cancel(
            Minecraft client
    ) {

        if (keyframes.isEmpty()) {

            clearState();

            return;
        }

        finish(
                client,
                keyframes.get(0)
        );
    }

    public static boolean isActive() {

        return active || waitingForSpectator;
    }

    private static void clearState() {

        keyframes = List.of();

        waitingForSpectator = false;
        active = false;

        activePlayerId = null;

        previousGameType = null;
        previousCameraType = null;

        eyeHeight = 0.0D;

        startTimeNanos = 0L;
        requestTimeNanos = 0L;
    }
}
