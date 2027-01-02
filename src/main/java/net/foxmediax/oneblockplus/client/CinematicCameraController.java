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
        activePlayerId = playerId;

        Vec3 initialPosition = player.getEyePosition();
        Vec3 lookDirection = player.getViewVector(1.0F);

        if (lookDirection.lengthSqr() < 0.000001D) {
            lookDirection = new Vec3(0.0D, 0.0D, 1.0D);
        } else {
            lookDirection = lookDirection.normalize();
        }

        Vec3 initialLookAt =
                initialPosition.add(lookDirection.scale(12.0D));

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
            GameType originalGameType,
            Vec3 initialPosition,
            Vec3 initialLookAt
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
                CinematicVillageRoutePlanner.adapt(
                        level,
                        createGeneratedVillagePath(
                                level,
                                initialPosition,
                                initialLookAt
                        )
                );

        clientKeyframes = List.copyOf(path);
        clientStartTimeNanos = 0L;
        clientRotationInitialized = false;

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
        serverPlayer.setCamera(cameraEntity);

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

    private static List<Keyframe> createGeneratedVillagePath(
            ServerLevel level,
            Vec3 initialPosition,
            Vec3 initialLookAt
    ) {

        Vec3 villageCenter = new Vec3(
                -18.0D,
                getSurfaceY(level, -18, 0) + 2.0D,
                0.0D
        );

        Vec3 overviewPosition = new Vec3(
                -18.5D,
                getSurfaceY(level, -18, -58) + 42.0D,
                -58.5D
        );

        Vec3 panoramicPosition = new Vec3(
                -18.0D,
                getSurfaceY(level, -18, -90) + 58.0D,
                -90.0D
        );

        return List.of(
                new Keyframe(overviewPosition, villageCenter, 0),

                new Keyframe(
                        new Vec3(-60.0D, getSurfaceY(level, -60, -32) + 18.0D, -32.0D),
                        new Vec3(-39.0D, getSurfaceY(level, -39, -7) + 4.0D, -7.0D),
                        180
                ),

                new Keyframe(
                        new Vec3(-28.0D, getSurfaceY(level, -28, -20) + 20.0D, -20.0D),
                        villageCenter,
                        160
                ),

                new Keyframe(
                        new Vec3(20.0D, getSurfaceY(level, 20, -32) + 18.0D, -32.0D),
                        new Vec3(0.0D, getSurfaceY(level, 0, -12) + 4.0D, -12.0D),
                        160
                ),

                new Keyframe(
                        new Vec3(-3.0D, getSurfaceY(level, -3, 40) + 18.0D, 40.0D),
                        new Vec3(-3.0D, getSurfaceY(level, -3, 22) + 4.0D, 22.0D),
                        160
                ),

                new Keyframe(panoramicPosition, villageCenter, 200),
                new Keyframe(panoramicPosition, villageCenter, 1),
                new Keyframe(panoramicPosition, villageCenter, 290),

                new Keyframe(
                        new Vec3(-45.0D, getSurfaceY(level, -45, -20) + 16.0D, -28.0D),
                        new Vec3(-39.0D, getSurfaceY(level, -39, -7) + 3.0D, -7.0D),
                        100
                ),

                new Keyframe(
                        new Vec3(-25.0D, getSurfaceY(level, -25, -30) + 16.0D, -28.0D),
                        new Vec3(-23.0D, getSurfaceY(level, -23, -18) + 3.0D, -18.0D),
                        90
                ),

                new Keyframe(
                        new Vec3(-13.0D, getSurfaceY(level, -13, 15) + 16.0D, 16.0D),
                        new Vec3(-16.0D, getSurfaceY(level, -16, 3) + 3.0D, 3.0D),
                        90
                ),

                new Keyframe(panoramicPosition, villageCenter, 100),

                new Keyframe(
                        new Vec3(17.0D, 76.0D, 18.0D),
                        new Vec3(0.5D, 61.5D, 0.5D),
                        220
                ),

                new Keyframe(
                        new Vec3(12.0D, 70.0D, 12.0D),
                        new Vec3(0.5D, 61.5D, 0.5D),
                        120
                ),

                new Keyframe(
                        new Vec3(7.5D, 66.5D, 8.5D),
                        new Vec3(0.5D, 61.5D, 0.5D),
                        424
                )
        );
    }

    private static int getSurfaceY(ServerLevel level, int x, int z) {
        return Math.max(
                level.getMinY() + 1,
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        x,
                        z
                )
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

                if (player.level().dimension().equals(
                        CinematicDimensionManager.DIMENSION_KEY
                )) {

                    CameraSession finaleSession =
                            startMainWorldFinale(player, session);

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
            activePlayerId = null;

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

        if (!(entity instanceof Display display)) {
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

        CameraPose pose = sample(path, elapsedTicks);

        if (pose == null) {
            pose = toPose(path.get(path.size() - 1));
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

        entity.setYRot(pose.yaw());
        entity.setXRot(pose.pitch());

        previousClientYaw = pose.yaw();
        previousClientPitch = pose.pitch();
    }

    /**
     * Переключает камеру в Overworld и запускает финальный маршрут к стартовому блоку.
     */
    private static CameraSession startMainWorldFinale(
            ServerPlayer player,
            CameraSession previousSession
    ) {

        ServerLevel mainLevel =
                CinematicDimensionManager.beginMainWorldFinale(player);

        if (mainLevel == null) {
            removeCameraEntity(previousSession.cameraEntity());
            return null;
        }

        removeCameraEntity(previousSession.cameraEntity());

        List<Keyframe> path = createMainWorldFinalePath();

        Display.BlockDisplay cameraEntity =
                new Display.BlockDisplay(EntityType.BLOCK_DISPLAY, mainLevel);

        CameraPose initialPose = toPose(path.get(0));

        cameraEntity.setPos(initialPose.position());
        cameraEntity.setYRot(initialPose.yaw());
        cameraEntity.setXRot(initialPose.pitch());
        cameraEntity.setNoGravity(true);

        if (!mainLevel.addFreshEntity(cameraEntity)) {

            cameraEntity.discard();

            OneBlockPlus.LOGGER.error(
                    "Could not create the main-world finale camera."
            );

            CinematicDimensionManager.finishCinematicSession(player);
            requestClientRestore();
            return null;
        }

        player.setDeltaMovement(Vec3.ZERO);
        player.setGameMode(GameType.SPECTATOR);
        player.setCamera(cameraEntity);

        long startTimeNanos = System.nanoTime();
        List<Keyframe> immutablePath = List.copyOf(path);

        clientKeyframes = immutablePath;
        clientStartTimeNanos = startTimeNanos;
        clientRotationInitialized = false;
        cameraAnchorEntityId = cameraEntity.getId();

        OneBlockPlus.LOGGER.info(
                "Main-world finale camera started. Duration: 820 ticks."
        );

        return new CameraSession(
                cameraEntity,
                immutablePath,
                startTimeNanos,
                previousSession.previousGameType(),
                previousSession.playerEyeHeight()
        );
    }

    private static List<Keyframe> createMainWorldFinalePath() {

        Vec3 blockCenter = new Vec3(0.5D, 61.5D, 0.5D);
        Vec3 openingPosition = new Vec3(17.0D, 76.0D, 18.0D);
        Vec3 middlePosition = new Vec3(12.0D, 70.0D, 12.0D);
        Vec3 closePosition = new Vec3(7.5D, 66.5D, 8.5D);

        return List.of(
                new Keyframe(openingPosition, blockCenter, 0),
                new Keyframe(openingPosition, blockCenter, 20),
                new Keyframe(middlePosition, blockCenter, 160),
                new Keyframe(closePosition, blockCenter, 160),
                new Keyframe(closePosition, blockCenter, 480)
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

        CinematicOneBlockAnimationManager.stop(
                (ServerLevel) camera.level()
        );

        removeCameraEntity(camera);

        CinematicDimensionManager.finishCinematicSession(player);

        requestClientRestore();

        OneBlockPlus.LOGGER.info(
                "Cinematic server camera finished for {}.",
                player.getName().getString()
        );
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
        previousClientYaw = 0.0F;
        previousClientPitch = 0.0F;
        clientRotationInitialized = false;
    }

    /**
     * Интерполяция Hermite с монотонными PCHIP-касательными.
     */
    private static CameraPose sample(
            List<Keyframe> path,
            double elapsedTicks
    ) {

        if (path.size() < 2) {
            return null;
        }

        float[] yawAngles = new float[path.size()];
        float[] pitchAngles = new float[path.size()];

        for (int i = 0; i < path.size(); i++) {

            CameraPose point = toPose(path.get(i));
            pitchAngles[i] = point.pitch();

            yawAngles[i] = (i == 0)
                    ? point.yaw()
                    : unwrapAngle(yawAngles[i - 1], point.yaw());
        }

        double segmentStart = 0.0D;

        for (int i = 1; i < path.size(); i++) {

            Keyframe from = path.get(i - 1);
            Keyframe to = path.get(i);
            double duration = to.durationTicks();

            if (duration <= 0.0D) {
                continue;
            }

            double segmentEnd = segmentStart + duration;

            if (elapsedTicks <= segmentEnd) {

                double progress = Math.clamp(
                        (elapsedTicks - segmentStart) / duration,
                        0.0D,
                        1.0D
                );

                Vec3 startVelocity = calculatePositionTangent(path, i - 1);
                Vec3 endVelocity = calculatePositionTangent(path, i);

                Vec3 position = hermite(
                        from.position(),
                        to.position(),
                        startVelocity.scale(duration),
                        endVelocity.scale(duration),
                        progress
                );

                float yaw = (float) hermite(
                        yawAngles[i - 1],
                        yawAngles[i],
                        calculateScalarTangent(yawAngles, path, i - 1) * duration,
                        calculateScalarTangent(yawAngles, path, i) * duration,
                        progress
                );

                float pitch = (float) hermite(
                        pitchAngles[i - 1],
                        pitchAngles[i],
                        calculateScalarTangent(pitchAngles, path, i - 1) * duration,
                        calculateScalarTangent(pitchAngles, path, i) * duration,
                        progress
                );

                pitch = Math.clamp(pitch, -89.9F, 89.9F);

                return new CameraPose(position, yaw, pitch);
            }

            segmentStart = segmentEnd;
        }

        return null;
    }

    private static Vec3 calculatePositionTangent(
            List<Keyframe> path,
            int index
    ) {

        int lastIndex = path.size() - 1;

        if (index <= 0) {
            double duration = path.get(1).durationTicks();
            if (duration <= 0.0D) return Vec3.ZERO;

            return path.get(1).position()
                    .subtract(path.get(0).position())
                    .scale(1.0D / duration);
        }

        if (index >= lastIndex) {
            double duration = path.get(index).durationTicks();
            if (duration <= 0.0D) return Vec3.ZERO;

            return path.get(index).position()
                    .subtract(path.get(index - 1).position())
                    .scale(1.0D / duration);
        }

        double previousDuration = path.get(index).durationTicks();
        double nextDuration = path.get(index + 1).durationTicks();

        if (previousDuration <= 0.0D || nextDuration <= 0.0D) {
            return Vec3.ZERO;
        }

        Vec3 previousDelta = path.get(index).position()
                .subtract(path.get(index - 1).position())
                .scale(1.0D / previousDuration);

        Vec3 nextDelta = path.get(index + 1).position()
                .subtract(path.get(index).position())
                .scale(1.0D / nextDuration);

        return new Vec3(
                monotoneTangent(previousDelta.x, nextDelta.x, previousDuration, nextDuration),
                monotoneTangent(previousDelta.y, nextDelta.y, previousDuration, nextDuration),
                monotoneTangent(previousDelta.z, nextDelta.z, previousDuration, nextDuration)
        );
    }

    private static double calculateScalarTangent(
            float[] values,
            List<Keyframe> path,
            int index
    ) {

        int lastIndex = values.length - 1;

        if (index <= 0) {
            double duration = path.get(1).durationTicks();
            if (duration <= 0.0D) return 0.0D;
            return (values[1] - values[0]) / duration;
        }

        if (index >= lastIndex) {
            double duration = path.get(index).durationTicks();
            if (duration <= 0.0D) return 0.0D;
            return (values[index] - values[index - 1]) / duration;
        }

        double previousDuration = path.get(index).durationTicks();
        double nextDuration = path.get(index + 1).durationTicks();

        if (previousDuration <= 0.0D || nextDuration <= 0.0D) {
            return 0.0D;
        }

        double previousDelta =
                (values[index] - values[index - 1]) / previousDuration;

        double nextDelta =
                (values[index + 1] - values[index]) / nextDuration;

        return monotoneTangent(
                previousDelta,
                nextDelta,
                previousDuration,
                nextDuration
        );
    }

    private static double monotoneTangent(
            double previousDelta,
            double nextDelta,
            double previousDuration,
            double nextDuration
    ) {

        if (previousDuration <= 0.0D
                || nextDuration <= 0.0D
                || previousDelta == 0.0D
                || nextDelta == 0.0D
                || Math.signum(previousDelta) != Math.signum(nextDelta)) {
            return 0.0D;
        }

        double weight1 = 2.0D * nextDuration + previousDuration;
        double weight2 = nextDuration + 2.0D * previousDuration;

        double denominator =
                weight1 / previousDelta + weight2 / nextDelta;

        if (Math.abs(denominator) < 0.0000001D) {
            return 0.0D;
        }

        return (weight1 + weight2) / denominator;
    }

    private static Vec3 hermite(
            Vec3 start,
            Vec3 end,
            Vec3 startTangent,
            Vec3 endTangent,
            double t
    ) {

        return new Vec3(
                hermite(start.x, end.x, startTangent.x, endTangent.x, t),
                hermite(start.y, end.y, startTangent.y, endTangent.y, t),
                hermite(start.z, end.z, startTangent.z, endTangent.z, t)
        );
    }

    private static double hermite(
            double start,
            double end,
            double startTangent,
            double endTangent,
            double t
    ) {

        double t2 = t * t;
        double t3 = t2 * t;

        double h00 = 2.0D * t3 - 3.0D * t2 + 1.0D;
        double h10 = t3 - 2.0D * t2 + t;
        double h01 = -2.0D * t3 + 3.0D * t2;
        double h11 = t3 - t2;

        return h00 * start
                + h10 * startTangent
                + h01 * end
                + h11 * endTangent;
    }

    private static float unwrapAngle(
            float previousAngle,
            float currentAngle
    ) {

        float difference = (currentAngle - previousAngle) % 360.0F;

        if (difference >= 180.0F) difference -= 360.0F;
        if (difference < -180.0F) difference += 360.0F;

        return previousAngle + difference;
    }

    private static CameraPose toPose(Keyframe keyframe) {

        Vec3 direction = keyframe.lookAt().subtract(keyframe.position());

        if (direction.lengthSqr() < 0.000001D) {
            return new CameraPose(keyframe.position(), 0.0F, 0.0F);
        }

        direction = direction.normalize();

        double horizontalLength =
                Math.sqrt(direction.x * direction.x + direction.z * direction.z);

        float pitch = (float) -Math.toDegrees(
                Math.atan2(direction.y, horizontalLength)
        );

        float yaw = (float) Math.toDegrees(
                Math.atan2(-direction.x, direction.z)
        );

        return new CameraPose(keyframe.position(), yaw, pitch);
    }

    public static boolean isActive() {
        return active;
    }
}
