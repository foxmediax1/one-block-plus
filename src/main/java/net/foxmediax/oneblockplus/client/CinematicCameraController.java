
package net.foxmediax.oneblockplus.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

public final class CinematicCameraController {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static final int CLIENT_INTERPOLATION_TICKS = 2;

    /*
     * Серверные маршруты.
     * Эта карта изменяется только серверным потоком.
     */
    private static final Map<UUID, CameraSession> SERVER_SESSIONS =
            new HashMap<>();

    /*
     * Состояние клиентской части.
     */
    private static volatile boolean active;
    private static volatile boolean restoreClientRequested;

    private static volatile int cameraAnchorEntityId = -1;

    private static UUID activePlayerId;

    private static CameraType previousCameraType;
    private static boolean previousViewBobbing;
    private static boolean viewBobbingCaptured;

    private static boolean serverTickRegistered;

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
     * Положение и ориентация камеры.
     */
    private record CameraPose(
            Vec3 position,
            float yaw,
            float pitch
    ) {
    }

    /**
     * Данные серверной катсцены.
     */
    private record CameraSession(
            Display.BlockDisplay cameraEntity,
            List<Keyframe> keyframes,
            long startTimeNanos,
            GameType previousGameType,
            double playerEyeHeight
    ) {
    }

    /**
     * Регистрирует обновление маршрутов
     * на серверном потоке.
     */
    public static void registerServerTick() {

        if (serverTickRegistered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicCameraController::onServerTick
        );

        serverTickRegistered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic server camera controller registered."
        );
    }

    /**
     * Запускает демонстрационный маршрут F7.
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

        var server =
                client.getSingleplayerServer();

        if (server == null) {

            OneBlockPlus.LOGGER.warn(
                    "Cinematic camera test requires a singleplayer world."
            );

            return;
        }

        var player =
                client.player;

        UUID playerId =
                player.getUUID();

        GameType originalGameType =
                client.gameMode.getPlayerMode();

        /*
         * Сохраняем настройки клиента.
         */
        previousCameraType =
                client.options.getCameraType();

        previousViewBobbing =
                client.options.bobView().get();

        viewBobbingCaptured = true;

        /*
         * Отключаем покачивание.
         */
        client.options.bobView().set(false);

        /*
         * Включаем вид от первого лица.
         */
        client.options.setCameraType(
                CameraType.FIRST_PERSON
        );

        activePlayerId = playerId;

        active = true;
        restoreClientRequested = false;

        cameraAnchorEntityId = -1;

        /*
         * Начальная позиция камеры — глаза игрока.
         */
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
         * Маршрут демонстрации.
         * Общая продолжительность — около 10 секунд.
         */
        List<Keyframe> path = List.of(

                new Keyframe(
                        initialPosition,
                        initialLookAt,
                        0
                ),

                /*
                 * Отлёт назад и вверх.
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

        /*
         * Создаём сущность камеры на сервере.
         *
         * Вся последующая анимация будет рассчитываться
         * исключительно серверным обработчиком.
         */
        server.execute(() -> {

            ServerPlayer serverPlayer =
                    server.getPlayerList().getPlayer(
                            playerId
                    );

            if (serverPlayer == null) {

                requestClientRestore();

                return;
            }

            ServerLevel level =
                    (ServerLevel) serverPlayer.level();

            /*
             * BlockDisplay по умолчанию содержит AIR.
             *
             * Он не отображает блок, не имеет физики
             * и предназначен для плавного обновления
             * положения и ориентации на клиенте.
             */
            Display.BlockDisplay cameraEntity =
                    new Display.BlockDisplay(
                            EntityType.BLOCK_DISPLAY,
                            level
                    );

            CameraPose initialPose =
                    toPose(path.get(0));

            cameraEntity.setPos(
                    initialPose.position()
            );

            cameraEntity.setYRot(
                    initialPose.yaw()
            );

            cameraEntity.setXRot(
                    initialPose.pitch()
            );

            cameraEntity.setNoGravity(true);

            if (!level.addFreshEntity(cameraEntity)) {

                OneBlockPlus.LOGGER.error(
                        "Could not create cinematic camera entity."
                );

                requestClientRestore();

                return;
            }

            /*
             * Переключаем игрока в режим наблюдателя.
             */
            serverPlayer.setDeltaMovement(
                    Vec3.ZERO
            );

            serverPlayer.setGameMode(
                    GameType.SPECTATOR
            );

            /*
             * Назначаем сущность камерой игрока.
             *
             * Теперь Minecraft самостоятельно
             * связывает положение наблюдателя
             * с положением этой сущности.
             */
            serverPlayer.setCamera(
                    cameraEntity
            );

            /*
             * Сохраняем серверную сессию.
             */
            SERVER_SESSIONS.put(
                    playerId,
                    new CameraSession(
                            cameraEntity,
                            List.copyOf(path),
                            System.nanoTime(),
                            originalGameType,
                            serverPlayer.getEyeHeight()
                    )
            );

            /*
             * Передаём ID сущности клиенту.
             */
            cameraAnchorEntityId =
                    cameraEntity.getId();

            OneBlockPlus.LOGGER.info(
                    "Spectator camera entity created for {}.",
                    serverPlayer.getName().getString()
            );
        });

        OneBlockPlus.LOGGER.info(
                "Cinematic camera demonstration requested."
        );
    }

    /**
     * Серверный обработчик.
     *
     * Вызывается один раз за серверный тик.
     * Здесь перемещается только сущность камеры.
     */
    private static void onServerTick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<UUID, CameraSession>> iterator =
                SERVER_SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            Map.Entry<UUID, CameraSession> entry =
                    iterator.next();

            UUID playerId =
                    entry.getKey();

            CameraSession session =
                    entry.getValue();

            ServerPlayer player =
                    server.getPlayerList().getPlayer(
                            playerId
                    );

            Display.BlockDisplay camera =
                    session.cameraEntity();

            /*
             * Игрок вышел из мира.
             */
            if (player == null) {

                removeCameraEntity(camera);

                iterator.remove();

                requestClientRestore();

                continue;
            }

            /*
             * Камера была удалена.
             */
            if (camera.isRemoved()
                    || player.getCamera() != camera) {

                finishSession(
                        player,
                        session,
                        new CameraPose(
                                camera.position(),
                                camera.getYRot(),
                                camera.getXRot()
                        )
                );

                iterator.remove();

                continue;
            }

            /*
             * Время от начала маршрута.
             */
            double elapsedTicks =
                    (System.nanoTime() - session.startTimeNanos())
                            / NANOS_PER_TICK;

            /*
             * Рассчитываем новую точку маршрута.
             */
            CameraPose pose =
                    sample(
                            session.keyframes(),
                            elapsedTicks
                    );

            /*
             * Маршрут закончился.
             */
            if (pose == null) {

                CameraPose finalPose =
                        toPose(
                                session.keyframes().get(
                                        session.keyframes().size() - 1
                                )
                        );

                finishSession(
                        player,
                        session,
                        finalPose
                );

                iterator.remove();

                continue;
            }

            /*
             * Перемещаем серверную сущность камеры.
             *
             * LocalPlayer здесь вообще не изменяется.
             * Серверный игрок следует за камерой
             * через штатную механику spectator.
             */
            camera.setPos(
                    pose.position()
            );

            camera.setYRot(
                    pose.yaw()
            );

            camera.setXRot(
                    pose.pitch()
            );

            /*
             * Просим Minecraft синхронизировать
             * текущее состояние сущности.
             */
            camera.needsSync = true;
        }
    }

    /**
     * Клиентский обработчик.
     *
     * Включает интерполяцию у полученной сущности камеры
     * и восстанавливает пользовательские настройки.
     */
    public static void tick(
            Minecraft client
    ) {

        /*
         * Сервер сообщил о завершении катсцены.
         */
        if (restoreClientRequested) {

            /*
             * Возвращаем камеру на локального игрока.
             */
            if (client.player != null) {

                client.setCameraEntity(
                        client.player
                );
            }

            restoreClientOptions(client);

            restoreClientRequested = false;

            active = false;

            cameraAnchorEntityId = -1;

            activePlayerId = null;

            OneBlockPlus.LOGGER.info(
                    "Cinematic client camera restored."
            );

            return;
        }

        /*
         * Настраиваем интерполяцию сущности камеры.
         *
         * EntityType.BLOCK_DISPLAY имеет интервал
         * сетевой синхронизации в один тик.
         */
        int entityId =
                cameraAnchorEntityId;

        if (entityId < 0 || client.level == null) {
            return;
        }

        Entity entity =
                client.level.getEntity(entityId);

        if (entity instanceof Display display) {

            /*
             * Сглаживание сетевых обновлений
             * положения и поворота камеры.
             */
            display.getInterpolation()
                    .setInterpolationLength(
                            CLIENT_INTERPOLATION_TICKS
                    );

            /*
             * Дополнительно убеждаемся, что клиент
             * использует именно сущность камеры.
             */
            if (client.getCameraEntity() != entity) {

                client.setCameraEntity(
                        entity
                );
            }
        }
    }

    /**
     * Завершает серверную сессию.
     */
    private static void finishSession(
            ServerPlayer player,
            CameraSession session,
            CameraPose finalPose
    ) {

        Display.BlockDisplay camera =
                session.cameraEntity();

        Vec3 position =
                finalPose.position();

        float yaw =
                finalPose.yaw();

        float pitch =
                finalPose.pitch();

        /*
         * Фиксируем последнее положение сущности камеры.
         */
        if (!camera.isRemoved()) {

            camera.absSnapTo(
                    position.x,
                    position.y,
                    position.z,
                    yaw,
                    pitch
            );

            camera.needsSync = true;
        }

        /*
         * Возвращаем координаты самого игрока.
         *
         * Положение камеры задаёт уровень глаз,
         * поэтому вычитаем высоту глаз из координаты Y.
         */
        player.setDeltaMovement(
                Vec3.ZERO
        );

        player.absSnapTo(
                position.x,
                position.y - session.playerEyeHeight(),
                position.z,
                yaw,
                pitch
        );

        /*
         * Возвращаем камеру на самого игрока.
         */
        if (player.getCamera() != player) {

            player.setCamera(null);
        }

        /*
         * Восстанавливаем прежний режим игры.
         */
        if (session.previousGameType() != null) {

            player.setGameMode(
                    session.previousGameType()
            );
        }

        /*
         * Удаляем невидимую сущность камеры.
         */
        removeCameraEntity(camera);

        requestClientRestore();

        OneBlockPlus.LOGGER.info(
                "Cinematic server camera finished for {}.",
                player.getName().getString()
        );
    }

    /**
     * Удаляет сущность камеры.
     */
    private static void removeCameraEntity(
            Display.BlockDisplay camera
    ) {

        if (!camera.isRemoved()) {

            camera.remove(
                    Entity.RemovalReason.DISCARDED
            );
        }
    }

    /**
     * Запрашивает восстановление клиентских настроек.
     */
    private static void requestClientRestore() {

        cameraAnchorEntityId = -1;

        restoreClientRequested = true;
    }

    /**
     * Восстанавливает пользовательские настройки.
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
     * Интерполяция маршрута Catmull-Rom.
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
         * Подготавливаем углы и убираем скачки yaw.
         */
        for (int i = 0; i < path.size(); i++) {

            CameraPose point =
                    toPose(path.get(i));

            pitchAngles[i] =
                    point.pitch();

            if (i == 0) {

                yawAngles[i] =
                        point.yaw();

            } else {

                yawAngles[i] =
                        unwrapAngle(
                                yawAngles[i - 1],
                                point.yaw()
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
                 * Плавная траектория камеры.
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
                 * Плавное вращение.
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
     * Catmull-Rom для вектора.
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
     * Кубическая интерполяция.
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
     * в положение и вращение камеры.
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

    public static boolean isActive() {

        return active;
    }
}
