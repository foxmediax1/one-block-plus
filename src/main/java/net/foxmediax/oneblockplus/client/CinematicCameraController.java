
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

    private static final Map<UUID, CameraSession> SERVER_SESSIONS =
            new HashMap<>();

    private static volatile boolean active;
    private static volatile boolean restoreClientRequested;

    private static volatile int cameraAnchorEntityId = -1;

    /*
     * Маршрут и время запуска доступны клиентскому потоку.
     *
     * В одиночной игре обе стороны работают
     * в одном процессе и используют System.nanoTime().
     */
    private static volatile List<Keyframe> clientKeyframes =
            List.of();

    private static volatile long clientStartTimeNanos;

    /*
     * Предыдущие точные углы клиентской камеры.
     */
    private static float previousClientYaw;
    private static float previousClientPitch;

    private static boolean clientRotationInitialized;

    private static UUID activePlayerId;

    private static CameraType previousCameraType;

    private static boolean previousViewBobbing;
    private static boolean viewBobbingCaptured;

    private static boolean serverTickRegistered;

    private CinematicCameraController() {
    }

    /**
     * Контрольная точка маршрута.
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
     * Серверная сессия катсцены.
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
     * Регистрация серверного обновления.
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
     * Запускает кинематографический маршрут F7
     * над вступительной деревней.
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

        client.options.bobView().set(false);

        client.options.setCameraType(
                CameraType.FIRST_PERSON
        );

        activePlayerId =
                playerId;

        active = true;
        restoreClientRequested = false;

        cameraAnchorEntityId = -1;

        /*
         * Начальная позиция игрока.
         * В конце маршрута камера вернётся сюда.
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

        /*
         * Маршрут кинематографического облёта деревни.
         *
         * Первая точка — общий план острова.
         * Далее камера показывает основные зоны деревни.
         * Последняя точка возвращает игрока
         * на исходную позицию.
         */
        Vec3 villageCenter =
                new Vec3(
                        -18.0D,
                        50.0D,
                        0.0D
                );

        List<Keyframe> path = List.of(

                /*
                 * 1. Общий красивый план парящего острова.
                 */
                new Keyframe(
                        new Vec3(
                                -18.0D,
                                87.0D,
                                -58.0D
                        ),
                        villageCenter,
                        0
                ),

                /*
                 * 2. Пролёт возле первого дома и деревьев.
                 */
                new Keyframe(
                        new Vec3(
                                -48.0D,
                                59.0D,
                                -27.0D
                        ),
                        new Vec3(
                                -39.0D,
                                51.0D,
                                -7.0D
                        ),
                        90
                ),

                /*
                 * 3. Центральная площадь, рынок и мост.
                 */
                new Keyframe(
                        new Vec3(
                                -24.0D,
                                58.0D,
                                -12.0D
                        ),
                        new Vec3(
                                -16.0D,
                                50.0D,
                                -2.0D
                        ),
                        80
                ),

                /*
                 * 4. Фермы и работа жителей.
                 */
                new Keyframe(
                        new Vec3(
                                5.0D,
                                59.0D,
                                -29.0D
                        ),
                        new Vec3(
                                0.0D,
                                50.0D,
                                -12.0D
                        ),
                        75
                ),

                /*
                 * 5. Павильон, парк и фруктовый сад.
                 */
                new Keyframe(
                        new Vec3(
                                -3.0D,
                                60.0D,
                                32.0D
                        ),
                        new Vec3(
                                -3.0D,
                                50.0D,
                                22.0D
                        ),
                        75
                ),

                /*
                 * 6. Отдаление и общий вид деревни.
                 */
                new Keyframe(
                        new Vec3(
                                -16.0D,
                                105.0D,
                                -72.0D
                        ),
                        villageCenter,
                        100
                ),

                /*
                 * 7. Возвращение к игроку.
                 */
                new Keyframe(
                        initialPosition,
                        initialLookAt,
                        80
                )
        );

        /*
         * Передаём маршрут клиентской системе.
         */
        clientKeyframes =
                List.copyOf(path);

        clientStartTimeNanos = 0L;

        clientRotationInitialized = false;

        /*
         * Создаём сущность камеры на сервере.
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
             * Переключаем игрока в наблюдателя.
             */
            serverPlayer.setDeltaMovement(
                    Vec3.ZERO
            );

            serverPlayer.setGameMode(
                    GameType.SPECTATOR
            );

            /*
             * Привязываем игрока к сущности камеры.
             */
            serverPlayer.setCamera(
                    cameraEntity
            );

            /*
             * Фиксируем единое время старта.
             */
            long sessionStartTimeNanos =
                    System.nanoTime();

            SERVER_SESSIONS.put(
                    playerId,
                    new CameraSession(
                            cameraEntity,
                            List.copyOf(path),
                            sessionStartTimeNanos,
                            originalGameType,
                            serverPlayer.getEyeHeight()
                    )
            );

            /*
             * Клиент и сервер используют
             * один временной отсчёт.
             */
            clientStartTimeNanos =
                    sessionStartTimeNanos;

            cameraAnchorEntityId =
                    cameraEntity.getId();

            OneBlockPlus.LOGGER.info(
                    "Spectator camera created for {}.",
                    serverPlayer.getName().getString()
            );
        });

        OneBlockPlus.LOGGER.info(
                "Cinematic village camera demonstration requested."
        );
    }

    /**
     * Серверный обработчик.
     * Перемещает только сущность камеры.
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
             * Проверяем сущность камеры.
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

            double elapsedTicks =
                    (System.nanoTime() - session.startTimeNanos())
                            / NANOS_PER_TICK;

            CameraPose pose =
                    sample(
                            session.keyframes(),
                            elapsedTicks
                    );

            /*
             * Завершение маршрута.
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
             * Обновляем сущность камеры.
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

            camera.needsSync = true;
        }
    }

    /**
     * Клиентская обработка:
     * плавная позиция и точный поворот камеры.
     */
    public static void tick(
            Minecraft client
    ) {

        /*
         * Восстанавливаем камеру после завершения.
         */
        if (restoreClientRequested) {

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

            resetClientInterpolation();

            OneBlockPlus.LOGGER.info(
                    "Cinematic client camera restored."
            );

            return;
        }

        int entityId =
                cameraAnchorEntityId;

        if (entityId < 0 || client.level == null) {
            return;
        }

        Entity entity =
                client.level.getEntity(entityId);

        if (!(entity instanceof Display display)) {
            return;
        }

        /*
         * Сохраняем плавную интерполяцию позиции.
         */
        display.getInterpolation()
                .setInterpolationLength(
                        CLIENT_INTERPOLATION_TICKS
                );

        /*
         * Точный поворот рассчитываем на клиенте.
         * Сетевое округление yaw/pitch не влияет
         * на видимый кадр.
         */
        applyPreciseClientRotation(entity);

        /*
         * Используем созданную сущность как камеру.
         */
        if (client.getCameraEntity() != entity) {

            client.setCameraEntity(
                    entity
            );
        }
    }

    /**
     * Применяет точные углы маршрута на клиенте.
     *
     * yRotO и xRotO задают предыдущий угол,
     * а текущие yaw/pitch — новый.
     */
    private static void applyPreciseClientRotation(
            Entity entity
    ) {

        List<Keyframe> path =
                clientKeyframes;

        long startTime =
                clientStartTimeNanos;

        if (path.size() < 2
                || startTime <= 0L) {

            return;
        }

        double elapsedTicks =
                (System.nanoTime() - startTime)
                        / NANOS_PER_TICK;

        CameraPose pose =
                sample(
                        path,
                        elapsedTicks
                );

        if (pose == null) {

            pose =
                    toPose(
                            path.get(
                                    path.size() - 1
                            )
                    );
        }

        if (!clientRotationInitialized) {

            previousClientYaw =
                    pose.yaw();

            previousClientPitch =
                    pose.pitch();

            entity.yRotO =
                    pose.yaw();

            entity.xRotO =
                    pose.pitch();

            clientRotationInitialized = true;

        } else {

            /*
             * Сохраняем предыдущий точный угол,
             * рассчитанный по траектории.
             */
            entity.yRotO =
                    previousClientYaw;

            entity.xRotO =
                    previousClientPitch;
        }

        /*
         * Устанавливаем новый угол.
         */
        entity.setYRot(
                pose.yaw()
        );

        entity.setXRot(
                pose.pitch()
        );

        /*
         * Запоминаем его для следующего кадра.
         */
        previousClientYaw =
                pose.yaw();

        previousClientPitch =
                pose.pitch();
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
         * Устанавливаем окончательное состояние камеры.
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
         * Возвращаем игрока в последнюю точку.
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
         * Отсоединяем игрока от сущности камеры.
         */
        if (player.getCamera() != player) {

            player.setCamera(null);
        }

        /*
         * Восстанавливаем режим игры.
         */
        if (session.previousGameType() != null) {

            player.setGameMode(
                    session.previousGameType()
            );
        }

        /*
         * Удаляем невидимую камеру.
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
     * Запрашивает восстановление клиента.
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
     * Очищает клиентские данные интерполяции.
     */
    private static void resetClientInterpolation() {

        clientKeyframes = List.of();

        clientStartTimeNanos = 0L;

        previousClientYaw = 0.0F;
        previousClientPitch = 0.0F;

        clientRotationInitialized = false;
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
         * Подготавливаем углы контрольных точек.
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
                 * Позиция Catmull-Rom.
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
                 * Плавная интерполяция yaw.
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

                /*
                 * Плавная интерполяция pitch.
                 */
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
     * Кубическая интерполяция Catmull-Rom.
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
     * Убирает скачки при переходе через -180/180 градусов.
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
