package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CinematicBedrockClusterManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int FALL_TICKS = 58;
    private static final int FALL_HEIGHT = 52;

    private static final int SLAM_RISE_TICKS = 30;
    private static final int SLAM_TOTAL_TICKS = 60;

    /*
     * Менеджер автоматически удаляет массив,
     * если кат-сцена была прервана.
     */
    private static final int MAX_LIFETIME_TICKS = 1500;

    private static final String CLUSTER_TAG =
            "oneblockplus_cinematic_bedrock_cluster";

    private static final Map<
            ResourceKey<Level>,
            ClusterSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicBedrockClusterManager() {
    }

    private static final class ClusterPiece {

        private final Display.BlockDisplay entity;

        private final double offsetX;
        private final double offsetZ;
        private final double offsetY;

        private ClusterPiece(
                Display.BlockDisplay entity,
                double offsetX,
                double offsetZ,
                double offsetY
        ) {

            this.entity = entity;

            this.offsetX = offsetX;
            this.offsetZ = offsetZ;
            this.offsetY = offsetY;
        }
    }

    private static final class ClusterSession {

        private final ServerLevel level;

        private final int centerX;
        private final int centerZ;

        private final int groundY;

        private final Vec3 center;

        private final List<ClusterPiece> pieces =
                new ArrayList<>();

        private int elapsedTicks;

        private int slamTicks;

        private boolean impactProcessed;

        private boolean slamStarted;

        private boolean slamFinished;

        private ClusterSession(
                ServerLevel level,
                int centerX,
                int centerZ,
                int groundY
        ) {

            this.level = level;

            this.centerX = centerX;
            this.centerZ = centerZ;

            this.groundY = groundY;

            this.center = new Vec3(
                    centerX + 0.5D,
                    groundY + 1.0D,
                    centerZ + 0.5D
            );
        }
    }

    public static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicBedrockClusterManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock cluster manager registered."
        );
    }

    /**
     * Создаёт большое скопление бедрока в небе.
     */
    public static void start(
            ServerLevel level
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "Bedrock cluster cancelled: wrong dimension."
            );

            return;
        }

        stop(level);

        int groundY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        CENTER_X,
                        CENTER_Z
                ) - 1;

        ClusterSession session =
                new ClusterSession(
                        level,
                        CENTER_X,
                        CENTER_Z,
                        groundY
                );

        /*
         * Создаём объёмное скопление 5x5 блоков.
         */
        for (int offsetX = -2;
             offsetX <= 2;
             offsetX++) {

            for (int offsetZ = -2;
                 offsetZ <= 2;
                 offsetZ++) {

                int distance =
                        Math.abs(offsetX)
                                + Math.abs(offsetZ);

                double verticalOffset =
                        distance == 0 ? 2.0D
                                : distance <= 1 ? 1.0D
                                : 0.0D;

                Display.BlockDisplay display =
                        new Display.BlockDisplay(
                                EntityType.BLOCK_DISPLAY,
                                level
                        );

                display.setBlockState(
                        Blocks.BEDROCK.defaultBlockState()
                );

                display.setPos(
                        CENTER_X + offsetX,
                        groundY + FALL_HEIGHT + verticalOffset,
                        CENTER_Z + offsetZ
                );

                display.setNoGravity(true);

                display.addTag(CLUSTER_TAG);

                if (!level.addFreshEntity(display)) {

                    display.discard();

                    continue;
                }

                session.pieces.add(
                        new ClusterPiece(
                                display,
                                offsetX,
                                offsetZ,
                                verticalOffset
                        )
                );
            }
        }

        if (session.pieces.isEmpty()) {

            OneBlockPlus.LOGGER.error(
                    "Could not create cinematic bedrock cluster."
            );

            return;
        }

        SESSIONS.put(
                level.dimension(),
                session
        );

        Vec3 spawnPosition =
                session.center.add(
                        0.0D,
                        FALL_HEIGHT,
                        0.0D
                );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                spawnPosition,
                100,
                3.0D,
                2.0D,
                3.0D,
                0.3D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                spawnPosition,
                65,
                2.0D,
                2.0D,
                2.0D,
                0.2D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                spawnPosition,
                45,
                2.0D,
                2.0D,
                2.0D,
                0.08D
        );

        playSound(
                level,
                spawnPosition,
                "minecraft:entity.ender_dragon.growl",
                3.0F,
                0.55F
        );

        playSound(
                level,
                spawnPosition,
                "minecraft:entity.lightning_bolt.thunder",
                2.0F,
                0.7F
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock cluster spawned. Pieces: {}.",
                session.pieces.size()
        );
    }

    /**
     * Начинает подъём и удар бедрокового массива.
     */
    public static void beginSlam(
            ServerLevel level
    ) {

        ClusterSession session =
                SESSIONS.get(level.dimension());

        if (session == null
                || !session.impactProcessed
                || session.slamStarted) {

            return;
        }

        session.slamStarted = true;
        session.slamTicks = 0;

        playSound(
                level,
                session.center,
                "minecraft:entity.wither.spawn",
                2.0F,
                0.65F
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock cluster slam started."
        );
    }

    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                ClusterSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            ClusterSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()
                    || session.elapsedTicks >= MAX_LIFETIME_TICKS) {

                removePieces(session);

                iterator.remove();

                continue;
            }

            session.elapsedTicks++;

            if (!session.impactProcessed) {

                updateFalling(session);

            } else if (session.slamStarted
                    && !session.slamFinished) {

                updateSlam(session);

            } else {

                updateLanded(session);
            }
        }
    }

    /**
     * Плавное падение всего массива.
     */
    private static void updateFalling(
            ClusterSession session
    ) {

        double progress =
                Math.clamp(
                        session.elapsedTicks / (double) FALL_TICKS,
                        0.0D,
                        1.0D
                );

        double eased =
                progress * progress
                        * (3.0D - 2.0D * progress);

        double y =
                session.groundY
                        + FALL_HEIGHT
                        - FALL_HEIGHT * eased;

        double rotation =
                session.elapsedTicks * 0.035D;

        movePieces(
                session,
                y,
                rotation
        );

        if (session.elapsedTicks % 3 == 0) {

            Vec3 position =
                    new Vec3(
                            session.centerX + 0.5D,
                            y,
                            session.centerZ + 0.5D
                    );

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    position,
                    12,
                    1.8D,
                    1.5D,
                    1.8D,
                    0.08D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.PORTAL,
                    position,
                    6,
                    1.5D,
                    1.0D,
                    1.5D,
                    0.1D
            );
        }

        if (session.elapsedTicks >= FALL_TICKS) {

            processImpact(session);
        }
    }

    /**
     * Удар бедрокового массива о землю.
     */
    private static void processImpact(
            ClusterSession session
    ) {

        if (session.impactProcessed) {
            return;
        }

        session.impactProcessed = true;

        Vec3 impact =
                session.center;

        sendParticles(
                session.level,
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xFFFFFF
                ),
                impact,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendParticles(
                session.level,
                ParticleTypes.PORTAL,
                impact,
                140,
                4.0D,
                2.0D,
                4.0D,
                0.35D
        );

        sendParticles(
                session.level,
                ParticleTypes.ELECTRIC_SPARK,
                impact,
                110,
                3.0D,
                1.5D,
                3.0D,
                0.25D
        );

        sendParticles(
                session.level,
                ParticleTypes.END_ROD,
                impact,
                80,
                2.5D,
                2.0D,
                2.5D,
                0.12D
        );

        playSound(
                session.level,
                impact,
                "minecraft:entity.generic.explode",
                3.0F,
                0.6F
        );

        playSound(
                session.level,
                impact,
                "minecraft:entity.lightning_bolt.thunder",
                3.0F,
                0.6F
        );

        emitWave(
                session,
                5.0D,
                24
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock cluster impact processed."
        );
    }

    /**
     * Массив вращается и выпускает волны.
     */
    private static void updateLanded(
            ClusterSession session
    ) {

        double rotation =
                session.elapsedTicks * 0.008D;

        double bob =
                Math.sin(session.elapsedTicks * 0.08D) * 0.12D;

        double y =
                session.groundY + 1.0D + bob;

        movePieces(
                session,
                y,
                rotation
        );

        if (session.elapsedTicks % 20 == 0) {

            double radius =
                    Math.min(
                            58.0D,
                            2.0D
                                    + (session.elapsedTicks - FALL_TICKS)
                                    * 0.055D
                    );

            emitWave(
                    session,
                    radius,
                    32
            );
        }

        if (session.elapsedTicks % 10 == 0) {

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    session.center,
                    14,
                    2.0D,
                    1.5D,
                    2.0D,
                    0.12D
            );
        }
    }

    /**
     * Поднимает массив и резко опускает его на землю.
     */
    private static void updateSlam(
            ClusterSession session
    ) {

        session.slamTicks++;

        double y;

        if (session.slamTicks <= SLAM_RISE_TICKS) {

            double progress =
                    session.slamTicks
                            / (double) SLAM_RISE_TICKS;

            double eased =
                    progress * progress
                            * (3.0D - 2.0D * progress);

            y =
                    session.groundY
                            + 1.0D
                            + 14.0D * eased;

        } else {

            double progress =
                    (session.slamTicks - SLAM_RISE_TICKS)
                            / (double) (
                            SLAM_TOTAL_TICKS - SLAM_RISE_TICKS
                    );

            double eased =
                    progress * progress
                            * (3.0D - 2.0D * progress);

            y =
                    session.groundY
                            + 15.0D
                            - 14.0D * eased;
        }

        double rotation =
                session.slamTicks * 0.22D;

        movePieces(
                session,
                y,
                rotation
        );

        if (session.slamTicks % 3 == 0) {

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    new Vec3(
                            session.centerX + 0.5D,
                            y,
                            session.centerZ + 0.5D
                    ),
                    16,
                    2.0D,
                    2.0D,
                    2.0D,
                    0.18D
            );
        }

        if (session.slamTicks < SLAM_TOTAL_TICKS) {
            return;
        }

        session.slamFinished = true;

        Vec3 impact =
                session.center;

        sendParticles(
                session.level,
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xFFFFFF
                ),
                impact,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendParticles(
                session.level,
                ParticleTypes.PORTAL,
                impact,
                180,
                5.0D,
                2.0D,
                5.0D,
                0.4D
        );

        sendParticles(
                session.level,
                ParticleTypes.ELECTRIC_SPARK,
                impact,
                140,
                4.0D,
                2.0D,
                4.0D,
                0.3D
        );

        sendParticles(
                session.level,
                ParticleTypes.END_ROD,
                impact,
                90,
                3.0D,
                2.0D,
                3.0D,
                0.15D
        );

        emitWave(
                session,
                58.0D,
                48
        );

        playSound(
                session.level,
                impact,
                "minecraft:entity.generic.explode",
                4.0F,
                0.5F
        );

        playSound(
                session.level,
                impact,
                "minecraft:entity.lightning_bolt.thunder",
                3.5F,
                0.65F
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock cluster slammed into the ground."
        );
    }

    /**
     * Перемещает отдельные блоки по вращающемуся массиву.
     */
    private static void movePieces(
            ClusterSession session,
            double y,
            double angle
    ) {

        double cos =
                Math.cos(angle);

        double sin =
                Math.sin(angle);

        float yaw =
                (float) Math.toDegrees(angle);

        for (ClusterPiece piece : session.pieces) {

            if (piece.entity.isRemoved()) {
                continue;
            }

            double rotatedX =
                    piece.offsetX * cos
                            - piece.offsetZ * sin;

            double rotatedZ =
                    piece.offsetX * sin
                            + piece.offsetZ * cos;

            piece.entity.setPos(
                    session.centerX + rotatedX,
                    y + piece.offsetY,
                    session.centerZ + rotatedZ
            );

            piece.entity.setYRot(yaw);

            piece.entity.setXRot(
                    (float) (
                            Math.sin(angle * 0.7D) * 3.0D
                    )
            );

            piece.entity.needsSync = true;
        }
    }

    /**
     * Создаёт кольцевую волну электрических частиц.
     */
    private static void emitWave(
            ClusterSession session,
            double radius,
            int points
    ) {

        double y =
                session.groundY + 1.3D;

        for (int i = 0; i < points; i++) {

            double angle =
                    Math.PI * 2.0D * i / points;

            Vec3 position =
                    new Vec3(
                            session.centerX + 0.5D
                                    + Math.cos(angle) * radius,
                            y,
                            session.centerZ + 0.5D
                                    + Math.sin(angle) * radius
                    );

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    position,
                    4,
                    0.16D,
                    0.2D,
                    0.16D,
                    0.08D
            );

            if (i % 2 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.PORTAL,
                        position,
                        2,
                        0.12D,
                        0.12D,
                        0.12D,
                        0.04D
                );
            }
        }
    }

    private static <T extends ParticleOptions> void sendParticles(
            ServerLevel level,
            T particle,
            Vec3 position,
            int count,
            double spreadX,
            double spreadY,
            double spreadZ,
            double speed
    ) {

        level.sendParticles(
                particle,
                true,
                true,
                position.x,
                position.y,
                position.z,
                count,
                spreadX,
                spreadY,
                spreadZ,
                speed
        );
    }

    private static void playSound(
            ServerLevel level,
            Vec3 position,
            String sound,
            float volume,
            float pitch
    ) {

        String command =
                String.format(
                        Locale.ROOT,
                        "playsound %s master @a %.2f %.2f %.2f %.2f %.2f",
                        sound,
                        position.x,
                        position.y,
                        position.z,
                        volume,
                        pitch
                );

        var source =
                level.getServer()
                        .createCommandSourceStack()
                        .withLevel(level)
                        .withPosition(position)
                        .withPermission(
                                PermissionSet.ALL_PERMISSIONS
                        );

        level.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        command
                );
    }

    private static void removePieces(
            ClusterSession session
    ) {

        for (ClusterPiece piece : session.pieces) {

            if (!piece.entity.isRemoved()) {
                piece.entity.discard();
            }
        }
    }

    public static void stop(
            ServerLevel level
    ) {

        ClusterSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session == null) {
            return;
        }

        removePieces(session);

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock cluster stopped."
        );
    }
}