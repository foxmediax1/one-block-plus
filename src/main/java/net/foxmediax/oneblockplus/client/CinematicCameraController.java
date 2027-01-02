package net.foxmediax.oneblockplus.client;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;
import net.foxmediax.oneblockplus.core.CinematicFinaleDimensionManager;
import net.foxmediax.oneblockplus.core.CinematicOneBlockAnimationManager;
import net.foxmediax.oneblockplus.core.CinematicWorldBuildManager;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public final class CinematicCameraController {

    private static final double NANOS_PER_TICK = 50_000_000.0D;

    private static final Map<UUID, CameraSession> SERVER_SESSIONS =
            new HashMap<>();

    private static volatile boolean active;
    private static volatile boolean launchPending;
    private static volatile boolean restoreClientRequested;
    private static volatile int cameraAnchorEntityId = -1;

    private static volatile List<Keyframe> clientKeyframes = List.of();
    private static volatile long clientStartTimeNanos;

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

    /**
     * Поза камеры для рендера текущего кадра.
     */
    public record RenderPose(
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
     */
    public static void playDemo(Minecraft client) {

        if (client.player == null
                || client.level == null
                || client.gameMode == null
                || isActive()
                || launchPending) {
            return;
        }

        MinecraftServer server = client.getSingleplayerServer();

        if (server == null) {
            OneBlockPlus.LOGGER.warn(
                    "Cinematic camera test requires a singleplayer world."
            );
            return;
        }

        var player = client.player;
        UUID playerId = player.getUUID();
        GameType originalGameType = client.gameMode.getPlayerMode();

        previousCameraType = client.options.getCameraType();
        previousViewBobbing = client.options.bobView().get();
        viewBobbingCaptured = true;

        client.options.bobView().set(false);
        client.options.setCameraType(CameraType.FIRST_PERSON);

        launchPending = true;
        restoreClientRequested = false;
        cameraAnchorEntityId = -1;

        server.execute(() -> {

            ServerPlayer serverPlayer =
                    server.getPlayerList().getPlayer(playerId);

            if (serverPlayer == null) {
                CinematicDimensionManager.forgetWelcomeIntro(playerId);
                cancelLaunch();
                return;
            }

            /*
             * Деревня и разрушение должны выполняться только в отдельном измерении.
             */
            if (!serverPlayer.level().dimension().equals(
                    CinematicDimensionManager.DIMENSION_KEY
            )) {
                serverPlayer.sendSystemMessage(
                        Component.literal(
                                "One Block+: сначала перейдите в cinematic_world через cinematic_world_preview."
                        )
                );

                CinematicDimensionManager.abortWelcomeIntro(serverPlayer);
                cancelLaunch();
                return;
            }

            boolean accepted = CinematicWorldBuildManager.begin(
                    serverPlayer,
                    success -> {

                        if (!success) {

                            ServerPlayer failedPlayer =
                                    server.getPlayerList().getPlayer(playerId);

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
                                originalGameType
                        );
                    }
            );

            if (!accepted) {
                serverPlayer.sendSystemMessage(
                        Component.literal(
                                "One Block+: подготовка катсцены уже выполняется."
                        )
                );

                CinematicDimensionManager.abortWelcomeIntro(serverPlayer);
                cancelLaunch();
            }
        });

        OneBlockPlus.LOGGER.info(
                "Cinematic world preparation requested by {}.",
                player.getName().getString()
        );
    }

    private static void startCameraSession(
            MinecraftServer server,
            UUID playerId,
            GameType originalGameType
    ) {

        ServerPlayer serverPlayer =
                server.getPlayerList().getPlayer(playerId);

        if (serverPlayer == null) {
            CinematicDimensionManager.forgetWelcomeIntro(playerId);
            cancelLaunch();
            return;
        }

        ServerLevel level = (ServerLevel) serverPlayer.level();

        List<Keyframe> path =
                CinematicVillageRoutePlanner.adapt(level);

        clientKeyframes = List.copyOf(path);
        clientStartTimeNanos = 0L;

        Display.BlockDisplay cameraEntity =
                new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, level);

        CameraPose initialPose = toPose(path.get(0));

        cameraEntity.setPos(initialPose.position());
        cameraEntity.setYRot(initialPose.yaw());
        cameraEntity.setXRot(initialPose.pitch());
        cameraEntity.setNoGravity(true);

        if (!level.addFreshEntity(cameraEntity)) {

            OneBlockPlus.LOGGER.error(
                    "Could not create cinematic camera entity."
            );

            CinematicWorldBuildManager.finish(level);
            CinematicDimensionManager.abortWelcomeIntro(serverPlayer);
            cancelLaunch();
            return;
        }

        serverPlayer.setDeltaMovement(Vec3.ZERO);
        serverPlayer.setGameMode(GameType.SPECTATOR);
        attachPlayerToCamera(serverPlayer, cameraEntity);

        long sessionStartTimeNanos = System.nanoTime();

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

        clientStartTimeNanos = sessionStartTimeNanos;
        cameraAnchorEntityId = cameraEntity.getId();

        launchPending = false;
        active = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic camera started. World reconstruction is running."
        );
    }

    private static void onServerTick(MinecraftServer server) {

        Iterator<Map.Entry<UUID, CameraSession>> iterator =
                SERVER_SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            Map.Entry<UUID, CameraSession> entry = iterator.next();
            UUID playerId = entry.getKey();
            CameraSession session = entry.getValue();

            ServerPlayer player =
                    server.getPlayerList().getPlayer(playerId);

            Display.BlockDisplay camera = session.cameraEntity();

            if (player == null) {

                ServerLevel cameraLevel = (ServerLevel) camera.level();

                if (cameraLevel.dimension().equals(
                        CinematicDimensionManager.DIMENSION_KEY
                )) {
                    CinematicWorldBuildManager.finish(cameraLevel);
                } else {
                    CinematicOneBlockAnimationManager.stop(cameraLevel);
                }

                removeCameraEntity(camera);
                CinematicDimensionManager.forgetWelcomeIntro(playerId);
                iterator.remove();
                requestClientRestore();
                continue;
            }

            if (camera.isRemoved() || player.getCamera() != camera) {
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

            CameraPose pose = sample(session.keyframes(), elapsedTicks);

            if (pose == null) {

                ResourceKey<Level> playerDimension =
                        player.level().dimension();

                if (playerDimension.equals(
                        CinematicDimensionManager.DIMENSION_KEY
                )) {

                    CameraSession finaleSession =
                            startFinaleDimensionFinale(player, session);

                    if (finaleSession != null) {
                        entry.setValue(finaleSession);
                        continue;
                    }

                    iterator.remove();
                    requestClientRestore();
                    continue;
                }

                CameraPose finalPose =
                        toPose(session.keyframes().get(
                                session.keyframes().size() - 1
                        ));

                finishSession(player, session, finalPose);
                iterator.remove();

                /*
                 * Финальная сцена в отдельном измерении завершена:
                 * отключаем измерения кат-сцены, освобождая память
                 * клиента и сервера.
                 */
                if (playerDimension.equals(
                        CinematicDimensionManager.FINALE_DIMENSION_KEY
                )) {

                    CinematicDimensionManager
                            .disableCinematicDimensions(server);
                }

                continue;
            }

            camera.setPos(pose.position());
            camera.setYRot(pose.yaw());
            camera.setXRot(pose.pitch());
            camera.needsSync = true;
        }
    }

    public static void tick(Minecraft client) {

        if (restoreClientRequested) {

            if (client.player != null) {
                client.setCameraEntity(client.player);
            }

            restoreClientOptions(client);

            restoreClientRequested = false;
            launchPending = false;
            active = false;
            cameraAnchorEntityId = -1;

            resetClientInterpolation();

            OneBlockPlus.LOGGER.info(
                    "Cinematic client camera restored."
            );

            return;
        }

        int entityId = cameraAnchorEntityId;

        if (entityId < 0 || client.level == null) {
            return;
        }

        Entity entity = client.level.getEntity(entityId);

        if (!(entity instanceof Display)) {
            return;
        }

        applyPreciseClientRotation(entity);

        if (client.getCameraEntity() != entity) {
            client.setCameraEntity(entity);
        }
    }

    private static void applyPreciseClientRotation(Entity entity) {

        List<Keyframe> path = clientKeyframes;
        long startTime = clientStartTimeNanos;

        if (path.size() < 2 || startTime <= 0L) {
            return;
        }

        double elapsedTicks =
                (System.nanoTime() - startTime) / NANOS_PER_TICK;

        CameraPose current = sample(path, elapsedTicks);
        CameraPose previous = sample(
                path,
                Math.max(0.0D, elapsedTicks - 1.0D)
        );

        if (current == null) {
            current = toPose(path.get(path.size() - 1));
        }

        if (previous == null) {
            previous = current;
        }

        /*
         * На жёсткой склейке (телепортации в другую часть карты)
         * расстояние между позами велико. Не интерполируем поворот
         * через весь мир — фиксируем новый ракурс мгновенно.
         */
        if (previous.position().distanceToSqr(current.position()) > 16.0D) {
            previous = current;
        }

        /*
         * Предыдущее положение поворота берётся из той же временной
         * шкалы (elapsedTicks - 1), что и позиция в
         * CinematicCameraClientInterpolationMixin.
         *
         * Раньше yRotO/xRotO соответствовали времени прошлого тика,
         * а длительность тика не всегда равна 50 мс, из-за чего
         * интерполяция рендера не совпадала с реальным временем и
         * поворот подёргивался на границах тиков.
         */
        entity.yRotO = previous.yaw();
        entity.xRotO = previous.pitch();

        entity.setYRot(current.yaw());
        entity.setXRot(current.pitch());
    }

    /**
     * Переключает камеру в отдельное измерение oneblock_finale
     * и запускает финальный маршрут вокруг одиночного блока.
     */
    private static CameraSession startFinaleDimensionFinale(
            ServerPlayer player,
            CameraSession previousSession
    ) {

        ServerLevel finaleLevel =
                CinematicDimensionManager.beginFinaleDimension(player);

        if (finaleLevel == null) {
            removeCameraEntity(previousSession.cameraEntity());
            return null;
        }

        removeCameraEntity(previousSession.cameraEntity());

        CinematicFinaleDimensionManager.start(finaleLevel);

        List<Keyframe> path = createFinaleDimensionPath();

        Display.BlockDisplay cameraEntity =
                new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, finaleLevel);

        CameraPose initialPose = toPose(path.get(0));

        cameraEntity.setPos(initialPose.position());
        cameraEntity.setYRot(initialPose.yaw());
        cameraEntity.setXRot(initialPose.pitch());
        cameraEntity.setNoGravity(true);

        if (!finaleLevel.addFreshEntity(cameraEntity)) {

            cameraEntity.discard();

            OneBlockPlus.LOGGER.error(
                    "Could not create the finale dimension camera."
            );

            CinematicFinaleDimensionManager.stop(finaleLevel);

            CinematicDimensionManager.finishCinematicSession(player);
            requestClientRestore();
            return null;
        }

        player.setDeltaMovement(Vec3.ZERO);
        player.setGameMode(GameType.SPECTATOR);
        attachPlayerToCamera(player, cameraEntity);

        long startTimeNanos = System.nanoTime();
        List<Keyframe> immutablePath = List.copyOf(path);

        clientKeyframes = immutablePath;
        clientStartTimeNanos = startTimeNanos;
        cameraAnchorEntityId = cameraEntity.getId();

        OneBlockPlus.LOGGER.info(
                "Finale dimension camera started. Duration: {} ticks.",
                CinematicFinaleDimensionManager.TOTAL_DURATION_TICKS
        );

        return new CameraSession(
                cameraEntity,
                immutablePath,
                startTimeNanos,
                previousSession.previousGameType(),
                previousSession.playerEyeHeight()
        );
    }

    /**
     * Маршрут финальной сцены: плавный облёт одиночного блока
     * и удержание кадра во время белого экрана после молнии.
     */
    private static List<Keyframe> createFinaleDimensionPath() {

        Vec3 blockCenter = new Vec3(
                CinematicFinaleDimensionManager.SCENE_X,
                CinematicFinaleDimensionManager.SCENE_Y + 0.7D,
                CinematicFinaleDimensionManager.SCENE_Z
        );

        Vec3 openingPosition = new Vec3(11.5D, 205.0D, 11.5D);
        Vec3 orbitA = new Vec3(10.0D, 204.2D, -4.0D);
        Vec3 orbitB = new Vec3(0.5D, 203.6D, -9.5D);
        Vec3 orbitC = new Vec3(-8.5D, 203.0D, -4.5D);

        return List.of(
                new Keyframe(openingPosition, blockCenter, 0),
                new Keyframe(orbitA, blockCenter, 100),
                new Keyframe(orbitB, blockCenter, 100),
                new Keyframe(orbitC, blockCenter, 100),
                new Keyframe(orbitC, blockCenter, 100)
        );
    }

    private static void finishSession(
            ServerPlayer player,
            CameraSession session,
            CameraPose finalPose
    ) {

        Display.BlockDisplay camera = session.cameraEntity();

        Vec3 position = finalPose.position();
        float yaw = finalPose.yaw();
        float pitch = finalPose.pitch();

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

        detachPlayerFromCamera(player);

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
            player.setGameMode(session.previousGameType());
        }

        ServerLevel cameraLevel = (ServerLevel) camera.level();

        if (cameraLevel.dimension().equals(
                CinematicDimensionManager.FINALE_DIMENSION_KEY
        )) {
            CinematicFinaleDimensionManager.stop(cameraLevel);
        }

        CinematicOneBlockAnimationManager.stop(cameraLevel);

        removeCameraEntity(camera);

        CinematicDimensionManager.finishCinematicSession(player);

        requestClientRestore();

        OneBlockPlus.LOGGER.info(
                "Cinematic server camera finished for {}.",
                player.getName().getString()
        );
    }

    /**
     * Привязывает игрока к камере как пассажира.
     *
     * Пока игрок сидит на камере, сервер каждый тик сам
     * переносит его в позицию камеры (Entity.rideTick).
     * Это заменяет постоянные телепортации и убирает дёргание.
     */
    private static void attachPlayerToCamera(
            ServerPlayer player,
            Display.BlockDisplay camera
    ) {

        if (player.isPassenger()) {
            player.stopRiding();
        }

        player.setDeltaMovement(Vec3.ZERO);

        if (player.startRiding(camera, true, false)) {
            player.setCamera(camera);
        } else {
            OneBlockPlus.LOGGER.warn(
                    "Could not attach player to cinematic camera; using setCamera only."
            );

            player.setCamera(camera);
        }
    }

    /**
     * Отвязывает игрока от камеры перед возвратом в обычный режим.
     */
    private static void detachPlayerFromCamera(ServerPlayer player) {

        if (player.isPassenger()) {
            player.stopRiding();
        }
    }

    private static void removeCameraEntity(Display.BlockDisplay camera) {
        if (!camera.isRemoved()) {
            camera.remove(Entity.RemovalReason.DISCARDED);
        }
    }

    private static void cancelLaunch() {
        launchPending = false;
        cameraAnchorEntityId = -1;
        restoreClientRequested = true;
    }

    private static void requestClientRestore() {
        cameraAnchorEntityId = -1;
        restoreClientRequested = true;
    }

    private static void restoreClientOptions(Minecraft client) {

        if (viewBobbingCaptured) {
            client.options.bobView().set(previousViewBobbing);
            viewBobbingCaptured = false;
        }

        if (previousCameraType != null) {
            client.options.setCameraType(previousCameraType);
            previousCameraType = null;
        }
    }

    private static void resetClientInterpolation() {
        clientKeyframes = List.of();
        clientStartTimeNanos = 0L;
    }

    /**
     * Возвращает точную позу камеры для текущего кадра рендера.
     *
     * Вычисляется по реальному времени, поэтому позиция и поворот
     * меняются плавно на каждом кадре, независимо от частоты
     * клиентских тиков (20 TPS).
     */
    public static RenderPose sampleRenderPose(
            Entity cameraEntity
    ) {

        if (!active
                || cameraEntity == null
                || cameraEntity.getId() != cameraAnchorEntityId) {

            return null;
        }

        List<Keyframe> path =
                clientKeyframes;

        long startTime =
                clientStartTimeNanos;

        if (path == null
                || path.size() < 2
                || startTime <= 0L) {

            return null;
        }

        double elapsedTicks =
                (System.nanoTime() - startTime)
                        / NANOS_PER_TICK;

        CameraPose pose =
                sample(path, elapsedTicks);

        if (pose == null) {

            pose = toPose(
                    path.get(path.size() - 1)
            );
        }

        return new RenderPose(
                pose.position(),
                pose.yaw(),
                pose.pitch()
        );
    }

    /**
     * Интерполяция Hermite с монотонными PCHIP-касательными.
     * Алгоритм вынесен в {@link CinematicRouteSampler}.
     */
    private static CameraPose sample(
            List<Keyframe> path,
            double elapsedTicks
    ) {

        CinematicRouteSampler.Pose pose =
                CinematicRouteSampler.sample(path, elapsedTicks);

        if (pose == null) {
            return null;
        }

        return new CameraPose(
                pose.position(),
                pose.yaw(),
                pose.pitch()
        );
    }

    private static CameraPose toPose(Keyframe keyframe) {

        CinematicRouteSampler.Pose pose =
                CinematicRouteSampler.toPose(keyframe);

        return new CameraPose(
                pose.position(),
                pose.yaw(),
                pose.pitch()
        );
    }

    public static boolean isActive() {
        return active;
    }
}
