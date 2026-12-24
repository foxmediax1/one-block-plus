package net.foxmediax.oneblockplus.client;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;
import net.foxmediax.oneblockplus.core.CinematicWorldBuildManager;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class CinematicCameraController {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static final int CLIENT_INTERPOLATION_TICKS = 2;

    private static final Map<UUID, CameraSession> SERVER_SESSIONS =
            new HashMap<>();

    private static volatile boolean active;

    /*
     * Подготовка мира может продолжаться несколько секунд.
     * Пока она не закончена, повторно запускать F7 нельзя.
     */
    private static volatile boolean launchPending;

    private static volatile boolean restoreClientRequested;

    private static volatile int cameraAnchorEntityId = -1;

    private static volatile List<Keyframe> clientKeyframes =
            List.of();

    private static volatile long clientStartTimeNanos;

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
            float yaw,
            float pitch
    ) {
    }

    private record CameraSession(
            Display.BlockDisplay cameraEntity,
            List<Keyframe> keyframes,
            long startTimeNanos,
            GameType previousGameType,
            double playerEyeHeight
    ) {
    }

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
     * Запускает вступительную сцену через F7
     * или автоматически после приветственного окна.
     *
     * Сначала подготавливается территория.
     * Камера запускается только после завершения подготовки.
     */
    public static void playDemo(
            Minecraft client
    ) {

        if (client.player == null
                || client.level == null
                || client.gameMode == null
                || isActive()
                || launchPending) {

            return;
        }

        MinecraftServer server =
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

        launchPending = true;

        restoreClientRequested = false;

        cameraAnchorEntityId = -1;

        activePlayerId = playerId;

        /*
         * Сохраняем исходную позицию игрока.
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

            lookDirection = lookDirection.normalize();
        }

        Vec3 initialLookAt =
                initialPosition.add(
                        lookDirection.scale(12.0D)
                );

        /*
         * Вся дальнейшая подготовка выполняется
         * в серверном потоке.
         */
        server.execute(() -> {

            ServerPlayer serverPlayer =
                    server.getPlayerList().getPlayer(
                            playerId
                    );

            if (serverPlayer == null) {

                CinematicDimensionManager.forgetWelcomeIntro(
                        playerId
                );

                cancelLaunch();

                return;
            }

            /*
             * Не допускаем случайного построения
             * катсценической деревни в основном OneBlock-мире.
             */
            if (!serverPlayer.level()
                    .dimension()
                    .equals(CinematicDimensionManager.DIMENSION_KEY)) {

                serverPlayer.sendSystemMessage(
                        Component.literal(
                                "One Block+: сначала перейдите в cinematic_world через cinematic_world_preview."
                        )
                );

                /*
                 * Для автоматического запуска при ошибке
                 * возвращаем игрока к приветственному окну.
                 *
                 * При обычном F7-вызове метод ничего не меняет.
                 */
                CinematicDimensionManager.abortWelcomeIntro(
                        serverPlayer
                );

                cancelLaunch();

                return;
            }

            /*
             * Подготавливаем весь мир и деревню.
             */
            boolean accepted =
                    CinematicWorldBuildManager.begin(
                            serverPlayer,
                            success -> {

                                if (!success) {

                                    ServerPlayer failedPlayer =
                                            server.getPlayerList()
                                                    .getPlayer(playerId);

                                    if (failedPlayer != null) {

                                        CinematicDimensionManager.abortWelcomeIntro(
                                                failedPlayer
                                        );

                                    } else {

                                        CinematicDimensionManager.forgetWelcomeIntro(
                                                playerId
                                        );
                                    }

                                    cancelLaunch();

                                    return;
                                }

                                startCameraSession(
                                        server,
                                        playerId,
                                        originalGameType,
                                        initialPosition,
                                        initialLookAt
                                );
                            }
                    );

            if (!accepted) {

                serverPlayer.sendSystemMessage(
                        Component.literal(
                                "One Block+: подготовка катсцены уже выполняется."
                        )
                );

                CinematicDimensionManager.abortWelcomeIntro(
                        serverPlayer
                );

                cancelLaunch();
            }
        });

        OneBlockPlus.LOGGER.info(
                "Cinematic world preparation requested by {}.",
                player.getName().getString()
        );
    }

    /**
     * Создаёт камеру после подготовки мира.
     */
    private static void startCameraSession(
            MinecraftServer server,
            UUID playerId,
            GameType originalGameType,
            Vec3 initialPosition,
            Vec3 initialLookAt
    ) {

        ServerPlayer serverPlayer =
                server.getPlayerList().getPlayer(
                        playerId
                );

        if (serverPlayer == null) {

            CinematicDimensionManager.forgetWelcomeIntro(
                    playerId
            );

            cancelLaunch();

            return;
        }

        ServerLevel level =
                (ServerLevel) serverPlayer.level();

        /*
         * Маршрут рассчитывается по высоте уже загруженного мира.
         */
        List<Keyframe> path =
                createGeneratedVillagePath(
                        level,
                        initialPosition,
                        initialLookAt
                );

        clientKeyframes =
                List.copyOf(path);

        clientStartTimeNanos = 0L;

        clientRotationInitialized = false;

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

            CinematicWorldBuildManager.finish(level);

            CinematicDimensionManager.abortWelcomeIntro(
                    serverPlayer
            );

            cancelLaunch();

            return;
        }

        serverPlayer.setDeltaMovement(Vec3.ZERO);

        serverPlayer.setGameMode(GameType.SPECTATOR);

        serverPlayer.setCamera(cameraEntity);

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

        clientStartTimeNanos =
                sessionStartTimeNanos;

        cameraAnchorEntityId =
                cameraEntity.getId();

        /*
         * Теперь начинается реальная временная шкала сцены.
         * Построение блоков продолжится параллельно с камерой.
         */
        launchPending = false;

        active = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic camera started. World reconstruction is running."
        );
    }

    /**
     * Создаёт маршрут для настоящей деревни Minecraft.
     *
     * Все высоты рассчитываются по поверхности измерения.
     */
    private static List<Keyframe> createGeneratedVillagePath(
            ServerLevel level,
            Vec3 initialPosition,
            Vec3 initialLookAt
    ) {

        Vec3 villageCenter =
                new Vec3(
                        -18.0D,
                        getSurfaceY(level, -18, 0) + 2.0D,
                        0.0D
                );

        Vec3 overviewPosition =
                new Vec3(
                        -18.5D,
                        getSurfaceY(level, -18, -58) + 42.0D,
                        -58.5D
                );

        Vec3 panoramicPosition =
                new Vec3(
                        -18.0D,
                        getSurfaceY(level, -18, -90) + 58.0D,
                        -90.0D
                );

        return List.of(

                // 1. Высокий общий план.
                new Keyframe(
                        overviewPosition,
                        villageCenter,
                        0
                ),

                // 2. Западная часть деревни.
                new Keyframe(
                        new Vec3(
                                -60.0D,
                                getSurfaceY(level, -60, -32) + 18.0D,
                                -32.0D
                        ),
                        new Vec3(
                                -39.0D,
                                getSurfaceY(level, -39, -7) + 4.0D,
                                -7.0D
                        ),
                        180
                ),

                // 3. Центральная площадь.
                new Keyframe(
                        new Vec3(
                                -28.0D,
                                getSurfaceY(level, -28, -20) + 20.0D,
                                -20.0D
                        ),
                        villageCenter,
                        160
                ),

                // 4. Восточная часть.
                new Keyframe(
                        new Vec3(
                                20.0D,
                                getSurfaceY(level, 20, -32) + 18.0D,
                                -32.0D
                        ),
                        new Vec3(
                                0.0D,
                                getSurfaceY(level, 0, -12) + 4.0D,
                                -12.0D
                        ),
                        160
                ),

                // 5. Южная часть.
                new Keyframe(
                        new Vec3(
                                -3.0D,
                                getSurfaceY(level, -3, 40) + 18.0D,
                                40.0D
                        ),
                        new Vec3(
                                -3.0D,
                                getSurfaceY(level, -3, 22) + 4.0D,
                                22.0D
                        ),
                        160
                ),

                // 6. Переход к панораме.
                new Keyframe(
                        panoramicPosition,
                        villageCenter,
                        200
                ),

                // 7. Фиксация камеры.
                new Keyframe(
                        panoramicPosition,
                        villageCenter,
                        1
                ),

                // 8. Удержание панорамы.
                new Keyframe(
                        panoramicPosition,
                        villageCenter,
                        290
                ),

                // 9. Первый разрушенный участок.
                new Keyframe(
                        new Vec3(
                                -45.0D,
                                getSurfaceY(level, -45, -20) + 16.0D,
                                -28.0D
                        ),
                        new Vec3(
                                -39.0D,
                                getSurfaceY(level, -39, -7) + 3.0D,
                                -7.0D
                        ),
                        100
                ),

                // 10. Второй разрушенный участок.
                new Keyframe(
                        new Vec3(
                                -25.0D,
                                getSurfaceY(level, -25, -30) + 16.0D,
                                -28.0D
                        ),
                        new Vec3(
                                -23.0D,
                                getSurfaceY(level, -23, -18) + 3.0D,
                                -18.0D
                        ),
                        90
                ),

                // 11. Центральная часть.
                new Keyframe(
                        new Vec3(
                                -13.0D,
                                getSurfaceY(level, -13, 15) + 16.0D,
                                16.0D
                        ),
                        new Vec3(
                                -16.0D,
                                getSurfaceY(level, -16, 3) + 3.0D,
                                3.0D
                        ),
                        90
                ),

                // 12. Финальная панорама разрушенной деревни.
                new Keyframe(
                        panoramicPosition,
                        villageCenter,
                        100
                ),

                // 13. Отдаление от руин и переход к последнему блоку.
                new Keyframe(
                        new Vec3(
                                30.0D,
                                148.0D,
                                -48.0D
                        ),
                        new Vec3(
                                64.5D,
                                180.5D,
                                0.5D
                        ),
                        220
                ),

                // 14. Приближение к последнему блоку.
                new Keyframe(
                        new Vec3(
                                52.0D,
                                176.0D,
                                -18.0D
                        ),
                        new Vec3(
                                64.5D,
                                180.5D,
                                0.5D
                        ),
                        120
                ),

                // 15. Удержание финального кадра.
                new Keyframe(
                        new Vec3(
                                52.0D,
                                176.0D,
                                -18.0D
                        ),
                        new Vec3(
                                64.5D,
                                180.5D,
                                0.5D
                        ),
                        80
                )
        );
    }

    /**
     * Получает высоту поверхности.
     */
    private static int getSurfaceY(
            ServerLevel level,
            int x,
            int z
    ) {

        return Math.max(
                level.getMinY() + 1,
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        x,
                        z
                )
        );
    }

    /**
     * Серверное обновление камеры.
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

            if (player == null) {

                CinematicWorldBuildManager.finish(
                        (ServerLevel) camera.level()
                );

                removeCameraEntity(camera);

                CinematicDimensionManager.forgetWelcomeIntro(
                        playerId
                );

                iterator.remove();

                requestClientRestore();

                continue;
            }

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
     * Клиентское обновление камеры.
     */
    public static void tick(
            Minecraft client
    ) {

        if (restoreClientRequested) {

            if (client.player != null) {
                client.setCameraEntity(client.player);
            }

            restoreClientOptions(client);

            restoreClientRequested = false;

            launchPending = false;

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

        display.getInterpolation()
                .setInterpolationLength(
                        CLIENT_INTERPOLATION_TICKS
                );

        applyPreciseClientRotation(entity);

        if (client.getCameraEntity() != entity) {
            client.setCameraEntity(entity);
        }
    }

    /**
     * Точный расчёт поворота камеры на клиенте.
     */
    private static void applyPreciseClientRotation(
            Entity entity
    ) {

        List<Keyframe> path =
                clientKeyframes;

        long startTime =
                clientStartTimeNanos;

        if (path.size() < 2 || startTime <= 0L) {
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

            pose = toPose(
                    path.get(path.size() - 1)
            );
        }

        if (!clientRotationInitialized) {

            previousClientYaw = pose.yaw();

            previousClientPitch = pose.pitch();

            entity.yRotO = pose.yaw();

            entity.xRotO = pose.pitch();

            clientRotationInitialized = true;

        } else {

            entity.yRotO = previousClientYaw;

            entity.xRotO = previousClientPitch;
        }

        entity.setYRot(
                pose.yaw()
        );

        entity.setXRot(
                pose.pitch()
        );

        previousClientYaw = pose.yaw();

        previousClientPitch = pose.pitch();
    }

    /**
     * Завершает сессию камеры.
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

        player.setDeltaMovement(Vec3.ZERO);

        player.absSnapTo(
                position.x,
                position.y - session.playerEyeHeight(),
                position.z,
                yaw,
                pitch
        );

        if (player.getCamera() != player) {
            player.setCamera(null);
        }

        if (session.previousGameType() != null) {

            player.setGameMode(
                    session.previousGameType()
            );
        }

        removeCameraEntity(camera);

        /*
         * После окончания движения камеры освобождаем территорию.
         */
        CinematicWorldBuildManager.finish(
                (ServerLevel) camera.level()
        );

        /*
         * Если сцена была запущена из приветственного окна,
         * возвращаем игрока в основной мир.
         *
         * При обычном запуске через F7 этот метод ничего не меняет.
         */
        CinematicDimensionManager.finishWelcomeIntro(
                player
        );

        requestClientRestore();

        OneBlockPlus.LOGGER.info(
                "Cinematic server camera finished for {}.",
                player.getName().getString()
        );
    }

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
     * Отменяет запуск и восстанавливает клиентские настройки.
     */
    private static void cancelLaunch() {

        launchPending = false;

        cameraAnchorEntityId = -1;

        restoreClientRequested = true;
    }

    private static void requestClientRestore() {

        cameraAnchorEntityId = -1;

        restoreClientRequested = true;
    }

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

    private static void resetClientInterpolation() {

        clientKeyframes = List.of();

        clientStartTimeNanos = 0L;

        previousClientYaw = 0.0F;

        previousClientPitch = 0.0F;

        clientRotationInitialized = false;
    }

    /**
     * Вычисляет положение камеры по Catmull-Rom сплайну.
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

                Vec3 position =
                        catmullRom(
                                p0,
                                p1,
                                p2,
                                p3,
                                progress
                        );

                float yaw =
                        (float) catmullRom(
                                yawAngles[
                                        Math.max(0, i - 2)
                                        ],
                                yawAngles[i - 1],
                                yawAngles[i],
                                yawAngles[
                                        Math.min(
                                                path.size() - 1,
                                                i + 1
                                        )
                                        ],
                                progress
                        );

                float pitch =
                        (float) catmullRom(
                                pitchAngles[
                                        Math.max(0, i - 2)
                                        ],
                                pitchAngles[i - 1],
                                pitchAngles[i],
                                pitchAngles[
                                        Math.min(
                                                path.size() - 1,
                                                i + 1
                                        )
                                        ],
                                progress
                        );

                pitch = Math.clamp(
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
     * Рассчитывает направление взгляда камеры.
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

        direction = direction.normalize();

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