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

    /*
     * Продолжительность падения увеличена до 5 секунд.
     * Это позволяет камере дольше показывать весь массив.
     */
    private static final int FALL_TICKS = 100;

    /*
     * Начальная высота падения.
     */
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
     * Создаёт объёмное скопление бедрока в небе.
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
         * --------------------------------------------------
         * НИЖНИЙ СЛОЙ
         * --------------------------------------------------
         *
         * Широкое основание в форме объёмного ромба.
         * 45 блоков.
         */

        addLayer(
                session,
                3,
                5,
                0.0D
        );

        /*
         * --------------------------------------------------
         * СРЕДНИЙ СЛОЙ
         * --------------------------------------------------
         *
         * Сужает массив и формирует объём.
         * 21 блок.
         */

        addLayer(
                session,
                2,
                3,
                1.0D
        );

        /*
         * --------------------------------------------------
         * ВЕРХНИЙ СЛОЙ
         * --------------------------------------------------
         *
         * Центральная верхняя часть.
         * 5 блоков.
         *
         * Всего получается 71 блок бедрока.
         */

        addLayer(
                session,
                1,
                1,
                2.0D
        );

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
                        FALL_HEIGHT + 1.0D,
                        0.0D
                );

        /*
         * Начальная вспышка появления массива.
         */
        sendParticles(
                level,
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xA8D9FF
                ),
                spawnPosition,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                spawnPosition,
                150,
                3.5D,
                2.5D,
                3.5D,
                0.35D
        );

        sendParticles(
                level,
                ParticleTypes.ASH,
                spawnPosition,
                110,
                3.5D,
                2.5D,
                3.5D,
                0.025D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                spawnPosition,
                90,
                3.0D,
                2.0D,
                3.0D,
                0.2D
        );

        sendParticles(
                level,
                ParticleTypes.SOUL_FIRE_FLAME,
                spawnPosition,
                55,
                2.8D,
                2.0D,
                2.8D,
                0.06D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                spawnPosition,
                40,
                2.5D,
                2.0D,
                2.5D,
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
     * Добавляет один горизонтальный слой массива.
     */
    private static void addLayer(
            ClusterSession session,
            int radius,
            int maxManhattanDistance,
            double verticalOffset
    ) {

        for (int offsetX = -radius;
             offsetX <= radius;
             offsetX++) {

            for (int offsetZ = -radius;
                 offsetZ <= radius;
                 offsetZ++) {

                int distance =
                        Math.abs(offsetX)
                                + Math.abs(offsetZ);

                if (distance > maxManhattanDistance) {
                    continue;
                }

                addPiece(
                        session,
                        offsetX,
                        offsetZ,
                        verticalOffset
                );
            }
        }
    }

    /**
     * Создаёт отдельный блок бедрока.
     */
    private static void addPiece(
            ClusterSession session,
            double offsetX,
            double offsetZ,
            double offsetY
    ) {

        Display.BlockDisplay display =
                new Display.BlockDisplay(
                        EntityType.BLOCK_DISPLAY,
                        session.level
                );

        display.setBlockState(
                Blocks.BEDROCK.defaultBlockState()
        );

        display.setPos(
                session.centerX + offsetX,
                session.groundY + FALL_HEIGHT + offsetY,
                session.centerZ + offsetZ
        );

        display.setNoGravity(true);

        display.addTag(CLUSTER_TAG);

        if (!session.level.addFreshEntity(display)) {

            display.discard();

            return;
        }

        session.pieces.add(
                new ClusterPiece(
                        display,
                        offsetX,
                        offsetZ,
                        offsetY
                )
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

        /*
         * Падение постепенно ускоряется.
         */
        double eased =
                progress * progress;

        double y =
                session.groundY
                        + FALL_HEIGHT
                        - FALL_HEIGHT * eased;

        double rotation =
                session.elapsedTicks * 0.045D;

        movePieces(
                session,
                y,
                rotation
        );

        /*
         * Шлейф создаётся несколько раз в секунду.
         */
        if (session.elapsedTicks % 2 == 0) {

            Vec3 trailPosition =
                    new Vec3(
                            session.centerX + 0.5D,
                            y + 0.8D,
                            session.centerZ + 0.5D
                    );

            sendParticles(
                    session.level,
                    ParticleTypes.ASH,
                    trailPosition,
                    18,
                    3.5D,
                    1.8D,
                    3.5D,
                    0.025D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.SOUL_FIRE_FLAME,
                    trailPosition,
                    12,
                    2.8D,
                    1.5D,
                    2.8D,
                    0.055D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    trailPosition,
                    14,
                    2.8D,
                    1.5D,
                    2.8D,
                    0.14D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.PORTAL,
                    trailPosition,
                    8,
                    2.4D,
                    1.5D,
                    2.4D,
                    0.1D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.END_ROD,
                    trailPosition,
                    4,
                    2.2D,
                    1.2D,
                    2.2D,
                    0.035D
            );
        }

        /*
         * Дополнительное кольцо энергии вокруг массива.
         */
        if (session.elapsedTicks % 8 == 0) {

            emitFallingRing(
                    session,
                    y
            );
        }

        if (session.elapsedTicks >= FALL_TICKS) {

            processImpact(session);
        }
    }

    /**
     * Создаёт кольцо частиц вокруг падающего массива.
     */
    private static void emitFallingRing(
            ClusterSession session,
            double y
    ) {

        final int points = 12;
        final double radius = 4.2D;

        for (int i = 0; i < points; i++) {

            double angle =
                    Math.PI * 2.0D * i / points;

            Vec3 position =
                    new Vec3(
                            session.centerX + 0.5D
                                    + Math.cos(angle) * radius,
                            y + 0.4D,
                            session.centerZ + 0.5D
                                    + Math.sin(angle) * radius
                    );

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    position,
                    2,
                    0.025D,
                    0.025D,
                    0.025D,
                    0.08D
            );

            if (i % 3 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.SOUL_FIRE_FLAME,
                        position,
                        1,
                        0.025D,
                        0.025D,
                        0.025D,
                        0.03D
                );
            }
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
                ParticleTypes.CLOUD,
                impact,
                120,
                5.0D,
                1.0D,
                5.0D,
                0.18D
        );

        sendParticles(
                session.level,
                ParticleTypes.ASH,
                impact,
                190,
                4.5D,
                2.0D,
                4.5D,
                0.045D
        );

        sendParticles(
                session.level,
                ParticleTypes.SOUL_FIRE_FLAME,
                impact,
                120,
                4.0D,
                2.0D,
                4.0D,
                0.15D
        );

        sendParticles(
                session.level,
                ParticleTypes.PORTAL,
                impact,
                150,
                4.0D,
                2.0D,
                4.0D,
                0.3D
        );

        sendParticles(
                session.level,
                ParticleTypes.ELECTRIC_SPARK,
                impact,
                150,
                3.8D,
                2.0D,
                3.8D,
                0.25D
        );

        sendParticles(
                session.level,
                ParticleTypes.END_ROD,
                impact,
                90,
                3.0D,
                2.0D,
                3.0D,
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
                8.0D,
                36
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock cluster impact processed."
        );
    }

    /**
     * Массив вращается и выпускает волны после удара.
     */
    private static void updateLanded(
            ClusterSession session
    ) {

        double rotation =
                session.elapsedTicks * 0.006D;

        double bob =
                Math.sin(session.elapsedTicks * 0.08D) * 0.08D;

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

            sendParticles(
                    session.level,
                    ParticleTypes.ASH,
                    session.center,
                    10,
                    2.5D,
                    1.0D,
                    2.5D,
                    0.025D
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
                session.slamTicks * 0.14D;

        movePieces(
                session,
                y,
                rotation
        );

        if (session.slamTicks % 2 == 0) {

            Vec3 trailPosition =
                    new Vec3(
                            session.centerX + 0.5D,
                            y,
                            session.centerZ + 0.5D
                    );

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    trailPosition,
                    18,
                    2.5D,
                    2.0D,
                    2.5D,
                    0.18D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.SOUL_FIRE_FLAME,
                    trailPosition,
                    8,
                    2.0D,
                    1.5D,
                    2.0D,
                    0.08D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.ASH,
                    trailPosition,
                    12,
                    2.5D,
                    1.5D,
                    2.5D,
                    0.02D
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
                ParticleTypes.CLOUD,
                impact,
                160,
                5.5D,
                1.0D,
                5.5D,
                0.2D
        );

        sendParticles(
                session.level,
                ParticleTypes.ASH,
                impact,
                220,
                5.0D,
                2.5D,
                5.0D,
                0.05D
        );

        sendParticles(
                session.level,
                ParticleTypes.SOUL_FIRE_FLAME,
                impact,
                150,
                4.5D,
                2.0D,
                4.5D,
                0.16D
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
                160,
                4.5D,
                2.0D,
                4.5D,
                0.3D
        );

        sendParticles(
                session.level,
                ParticleTypes.END_ROD,
                impact,
                110,
                3.5D,
                2.0D,
                3.5D,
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
                            Math.sin(angle * 0.7D) * 6.0D
                    )
            );

            piece.entity.needsSync = true;
        }
    }

    /**
     * Создаёт кольцевую волну частиц от бедрока.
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

            if (i % 3 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.ASH,
                        position,
                        1,
                        0.12D,
                        0.1D,
                        0.12D,
                        0.02D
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