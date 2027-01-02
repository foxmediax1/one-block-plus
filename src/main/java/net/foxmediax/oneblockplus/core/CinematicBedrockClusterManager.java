package net.foxmediax.oneblockplus.core;

import net.foxmediax.oneblockplus.core.vfx.Vfx;
import net.foxmediax.oneblockplus.core.vfx.ShapeSpec;
import net.foxmediax.oneblockplus.core.vfx.Easings;

import com.mojang.math.Transformation;

import org.joml.Quaternionf;
import org.joml.Vector3f;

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

    private static final int FALL_TICKS = 100;
    private static final int FALL_HEIGHT = 52;

    private static final int SLAM_RISE_TICKS = 30;
    private static final int SLAM_TOTAL_TICKS = 60;

    private static final int MAX_LIFETIME_TICKS = 1500;

    private static final int SPHERE_GRID_RADIUS = 2;

    private static final double SPHERE_RADIUS_SQUARED = 5.1D;
    private static final double PIECE_SPACING = 0.92D;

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
        private final double offsetY;
        private final double offsetZ;

        private Vec3 convergeStart;

        private ClusterPiece(
                Display.BlockDisplay entity,
                double offsetX,
                double offsetY,
                double offsetZ
        ) {

            this.entity = entity;

            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.offsetZ = offsetZ;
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

        private boolean converging;
        private int convergeTicks;
        private int convergeDuration;
        private Vec3 convergeTarget;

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

            /*
             * Центр сферы находится на три блока выше
             * верхней поверхности, чтобы нижняя часть
             * шара не уходила в землю.
             */
            this.center = new Vec3(
                    centerX + 0.5D,
                    groundY + 3.0D,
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
     * Создаёт сферическое скопление бедрока в небе.
     */
    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "Bedrock cluster cancelled: wrong dimension."
            );

            return;
        }

        register();

        stop(level);

        int centerChunkX =
                Math.floorDiv(CENTER_X, 16);

        int centerChunkZ =
                Math.floorDiv(CENTER_Z, 16);

        int groundY;

        if (level.hasChunk(centerChunkX, centerChunkZ)) {

            groundY =
                    level.getHeight(
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            CENTER_X,
                            CENTER_Z
                    ) - 1;

        } else {

            groundY =
                    level.getSeaLevel() - 1;
        }

        ClusterSession session =
                new ClusterSession(
                        level,
                        CENTER_X,
                        CENTER_Z,
                        groundY
                );

        addSphere(session);

        if (session.pieces.isEmpty()) {

            OneBlockPlus.LOGGER.error(
                    "Could not create cinematic bedrock sphere."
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
                100,
                3.5D,
                2.5D,
                3.5D,
                0.30D
        );

        sendParticles(
                level,
                ParticleTypes.ASH,
                spawnPosition,
                75,
                3.5D,
                2.5D,
                3.5D,
                0.025D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                spawnPosition,
                60,
                3.0D,
                2.0D,
                3.0D,
                0.18D
        );

        sendParticles(
                level,
                ParticleTypes.SOUL_FIRE_FLAME,
                spawnPosition,
                35,
                2.8D,
                2.0D,
                2.8D,
                0.06D
        );

        Vfx.emitter()
                .shape(ShapeSpec.sphere(3.2F))
                .count(110)
                .lifetime(48)
                .speed(0.12F)
                .size(0.20F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0x5D9DBB,
                        0xB9F0FF,
                        0xFFFFFF
                )
                .trail(4)
                .play(
                        level,
                        spawnPosition
                );

        Vfx.dome(
                level,
                spawnPosition,
                6.0F,
                0x79DFFF,
                48
        );

        /*
         * Звуки появления бедрокового скопления.
         */
        playSound(
                level,
                spawnPosition,
                "minecraft:entity.ender_dragon.growl",
                8.0F,
                0.55F
        );

        playSound(
                level,
                spawnPosition,
                "minecraft:entity.lightning_bolt.thunder",
                7.0F,
                0.7F
        );

        playSound(
                level,
                spawnPosition,
                "minecraft:block.respawn_anchor.charge",
                8.0F,
                0.55F
        );

        playSound(
                level,
                spawnPosition,
                "minecraft:block.beacon.activate",
                6.0F,
                0.7F
        );

        /*
         * Дополнительные падающие группы начинаются
         * вместе с появлением главного скопления.
         */
        CinematicBedrockSkyfallManager.start(level);

        /*
         * ВАЖНО:
         * здесь больше не запускается EndermanOrbitManager.
         *
         * К моменту вызова этого метода эндермены
         * уже завершили схождение. Повторный запуск
         * создавал бы новую группу эндерменов.
         */

        OneBlockPlus.LOGGER.info(
                "Spherical cinematic bedrock cluster spawned. Pieces: {}.",
                session.pieces.size()
        );
    }

    /**
     * Формирует объёмную сферу из блоков.
     */
    private static void addSphere(
            ClusterSession session
    ) {

        for (int gridX = -SPHERE_GRID_RADIUS;
             gridX <= SPHERE_GRID_RADIUS;
             gridX++) {

            for (int gridY = -SPHERE_GRID_RADIUS;
                 gridY <= SPHERE_GRID_RADIUS;
                 gridY++) {

                for (int gridZ = -SPHERE_GRID_RADIUS;
                     gridZ <= SPHERE_GRID_RADIUS;
                     gridZ++) {

                    double distanceSquared =
                            gridX * gridX
                                    + gridY * gridY
                                    + gridZ * gridZ;

                    if (distanceSquared > SPHERE_RADIUS_SQUARED) {
                        continue;
                    }

                    addPiece(
                            session,
                            gridX * PIECE_SPACING,
                            gridY * PIECE_SPACING,
                            gridZ * PIECE_SPACING
                    );
                }
            }
        }
    }

    /**
     * Создаёт один блок внутри сферического массива.
     */
    private static void addPiece(
            ClusterSession session,
            double offsetX,
            double offsetY,
            double offsetZ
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
                session.center.x + offsetX
                        + 0.0D,
                session.center.y + FALL_HEIGHT + offsetY,
                session.center.z + offsetZ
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
                        offsetY,
                        offsetZ
                )
        );
    }

    /**
     * Начинает подъём и повторный удар массива.
     */
    public static void beginSlam(ServerLevel level) {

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

        Vfx.dome(
                level,
                session.center,
                7.0F,
                0xA5EDFF,
                48
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock cluster slam started."
        );
    }

    /**
     * Запускает красивое схождение скопления в маяк:
     * блоки бедрока спиралью втягиваются в его центр
     * и уменьшаются до полного исчезновения.
     */
    public static boolean convergeToBeacon(
            ServerLevel level,
            Vec3 target,
            int durationTicks
    ) {

        ClusterSession session =
                SESSIONS.get(level.dimension());

        if (session == null
                || session.pieces.isEmpty()) {
            return false;
        }

        session.converging = true;
        session.convergeTicks = 0;
        session.convergeDuration =
                Math.max(1, durationTicks);
        session.convergeTarget = target;

        for (ClusterPiece piece : session.pieces) {
            piece.convergeStart =
                    piece.entity.position();
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock cluster is converging into the beacon."
        );

        return true;
    }

    private static boolean updateConverge(
            ClusterSession session
    ) {

        session.convergeTicks++;

        double progress =
                Math.clamp(
                        session.convergeTicks
                                / (double) session.convergeDuration,
                        0.0D,
                        1.0D
                );

        double eased =
                progress * progress
                        * (3.0D - 2.0D * progress);

        double scale =
                Math.max(0.0D, 1.0D - eased);

        double spin =
                session.convergeTicks * 0.42D;

        float yaw =
                (float) Math.toDegrees(spin);

        Vec3 target =
                session.convergeTarget;

        for (ClusterPiece piece : session.pieces) {

            if (piece.entity.isRemoved()) {
                continue;
            }

            Vec3 start =
                    piece.convergeStart != null
                            ? piece.convergeStart
                            : piece.entity.position();

            /*
             * Спиральное смещение вокруг линии движения,
             * затухающее по мере приближения к маяку.
             */
            double angle =
                    spin + (piece.offsetX + piece.offsetZ) * 0.6D;

            double radius =
                    (1.0D - eased) * 0.9D;

            double x =
                    start.x
                            + (target.x - start.x) * eased
                            + Math.cos(angle) * radius;

            double y =
                    start.y
                            + (target.y - start.y) * eased
                            + Math.sin(angle) * radius * 0.5D;

            double z =
                    start.z
                            + (target.z - start.z) * eased
                            + Math.sin(angle) * radius;

            piece.entity.setPos(x, y, z);

            piece.entity.setYRot(yaw);
            piece.entity.setXRot(yaw * 0.5F);

            float pieceScale =
                    (float) scale;

            piece.entity.setTransformation(
                    new Transformation(
                            new Vector3f(),
                            new Quaternionf(),
                            new Vector3f(
                                    pieceScale,
                                    pieceScale,
                                    pieceScale
                            ),
                            new Quaternionf()
                    )
            );

            piece.entity.needsSync = true;
        }

        if (session.convergeTicks >= session.convergeDuration) {

            removePieces(session);

            OneBlockPlus.LOGGER.info(
                    "Cinematic bedrock cluster fully converged into the beacon."
            );

            return true;
        }

        return false;
    }

    private static void tick(MinecraftServer server) {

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

            if (session.converging) {

                if (updateConverge(session)) {
                    iterator.remove();
                }

                continue;
            }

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
     * Плавное падение главного бедрокового шара.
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
                        + 3.0D
                        + FALL_HEIGHT * (1.0D - eased);

        double rotation =
                session.elapsedTicks * 0.045D;

        movePieces(
                session,
                y,
                rotation
        );

        if (session.elapsedTicks % 2 == 0) {

            Vec3 trailPosition =
                    new Vec3(
                            session.centerX + 0.5D,
                            y,
                            session.centerZ + 0.5D
                    );

            sendParticles(
                    session.level,
                    ParticleTypes.ASH,
                    trailPosition,
                    10,
                    3.5D,
                    1.8D,
                    3.5D,
                    0.025D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.SOUL_FIRE_FLAME,
                    trailPosition,
                    6,
                    2.8D,
                    1.5D,
                    2.8D,
                    0.055D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    trailPosition,
                    8,
                    2.8D,
                    1.5D,
                    2.8D,
                    0.14D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.PORTAL,
                    trailPosition,
                    5,
                    2.4D,
                    1.5D,
                    2.4D,
                    0.1D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.END_ROD,
                    trailPosition,
                    3,
                    2.2D,
                    1.2D,
                    2.2D,
                    0.035D
            );
        }

        if (session.elapsedTicks % 8 == 0) {
            emitFallingRing(session, y);
        }

        if (session.elapsedTicks % 14 == 0) {
            emitSphereAura(session, y);
        }

        if (session.elapsedTicks >= FALL_TICKS) {
            processImpact(session);
        }
    }

    /**
     * Кольцо вокруг падающего шара.
     */
    private static void emitFallingRing(
            ClusterSession session,
            double y
    ) {

        final int points = 16;
        final double radius = 3.2D;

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
                    1,
                    0.025D,
                    0.025D,
                    0.025D,
                    0.08D
            );
        }
    }

    /**
     * Энергетическая оболочка вокруг шара.
     */
    private static void emitSphereAura(
            ClusterSession session,
            double y
    ) {

        Vec3 position =
                new Vec3(
                        session.centerX + 0.5D,
                        y,
                        session.centerZ + 0.5D
                );

        Vfx.emitter()
                .shape(ShapeSpec.sphere(3.0F))
                .count(30)
                .lifetime(24)
                .speed(0.055F)
                .size(0.12F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0x8ACDE8,
                        0xE8FCFF
                )
                .trail(3)
                .play(
                        session.level,
                        position
                );

        sendParticles(
                session.level,
                ParticleTypes.ELECTRIC_SPARK,
                position,
                10,
                2.4D,
                2.4D,
                2.4D,
                0.08D
        );
    }

    /**
     * Первый удар бедрокового шара о землю.
     */
    private static void processImpact(
            ClusterSession session
    ) {

        if (session.impactProcessed) {
            return;
        }

        session.impactProcessed = true;

        Vec3 impact =
                new Vec3(
                        session.centerX + 0.5D,
                        session.groundY + 1.2D,
                        session.centerZ + 0.5D
                );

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
                70,
                5.0D,
                1.0D,
                5.0D,
                0.18D
        );

        sendParticles(
                session.level,
                ParticleTypes.ASH,
                impact,
                100,
                4.5D,
                2.0D,
                4.5D,
                0.045D
        );

        sendParticles(
                session.level,
                ParticleTypes.SOUL_FIRE_FLAME,
                impact,
                70,
                4.0D,
                2.0D,
                4.0D,
                0.15D
        );

        sendParticles(
                session.level,
                ParticleTypes.PORTAL,
                impact,
                90,
                4.0D,
                2.0D,
                4.0D,
                0.3D
        );

        sendParticles(
                session.level,
                ParticleTypes.ELECTRIC_SPARK,
                impact,
                90,
                3.8D,
                2.0D,
                3.8D,
                0.25D
        );

        Vfx.emitter()
                .shape(ShapeSpec.sphere(4.0F))
                .count(120)
                .lifetime(38)
                .speed(0.18F)
                .size(0.20F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0x8ADFFF,
                        0xFFFFFF
                )
                .trail(4)
                .play(
                        session.level,
                        impact
                );

        Vfx.dome(
                session.level,
                impact,
                8.0F,
                0x9CEBFF,
                38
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
     * Шар вращается и выпускает волны после первого удара.
     */
    private static void updateLanded(
            ClusterSession session
    ) {

        double rotation =
                session.elapsedTicks * 0.006D;

        double bob =
                Math.sin(session.elapsedTicks * 0.08D) * 0.08D;

        double y =
                session.groundY + 3.0D + bob;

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

        if (session.elapsedTicks % 32 == 0) {

            Vec3 position =
                    new Vec3(
                            session.centerX + 0.5D,
                            y,
                            session.centerZ + 0.5D
                    );

            Vfx.dome(
                    session.level,
                    position,
                    5.5F,
                    0x79DFFF,
                    30
            );

            emitSphereAura(
                    session,
                    y
            );
        }

        if (session.elapsedTicks % 10 == 0) {

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    session.center,
                    8,
                    2.0D,
                    1.5D,
                    2.0D,
                    0.12D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.ASH,
                    session.center,
                    6,
                    2.5D,
                    1.0D,
                    2.5D,
                    0.025D
            );
        }
    }

    /**
     * Поднимает шар и резко опускает его на землю.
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
                            + 3.0D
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
                            + 17.0D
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
                    10,
                    2.5D,
                    2.0D,
                    2.5D,
                    0.18D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.SOUL_FIRE_FLAME,
                    trailPosition,
                    4,
                    2.0D,
                    1.5D,
                    2.0D,
                    0.08D
            );

            sendParticles(
                    session.level,
                    ParticleTypes.ASH,
                    trailPosition,
                    6,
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
                new Vec3(
                        session.centerX + 0.5D,
                        session.groundY + 1.2D,
                        session.centerZ + 0.5D
                );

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
                80,
                5.5D,
                1.0D,
                5.5D,
                0.2D
        );

        sendParticles(
                session.level,
                ParticleTypes.ASH,
                impact,
                110,
                5.0D,
                2.5D,
                5.0D,
                0.05D
        );

        sendParticles(
                session.level,
                ParticleTypes.SOUL_FIRE_FLAME,
                impact,
                75,
                4.5D,
                2.0D,
                4.5D,
                0.16D
        );

        sendParticles(
                session.level,
                ParticleTypes.PORTAL,
                impact,
                90,
                5.0D,
                2.0D,
                5.0D,
                0.4D
        );

        sendParticles(
                session.level,
                ParticleTypes.ELECTRIC_SPARK,
                impact,
                80,
                4.5D,
                2.0D,
                4.5D,
                0.3D
        );

        Vfx.emitter()
                .shape(ShapeSpec.sphere(5.5F))
                .count(160)
                .lifetime(48)
                .speed(0.2F)
                .size(0.22F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0x8ADFFF,
                        0xFFFFFF
                )
                .trail(5)
                .play(
                        session.level,
                        impact
                );

        Vfx.dome(
                session.level,
                impact,
                11.0F,
                0x9CEBFF,
                48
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

        /*
         * Сразу после повторного удара скопление
         * преобразуется в маяк, а его блоки
         * красиво втягиваются в маяк.
         */
        CinematicBedrockBeaconManager.transform(
                session.level
        );

        /*
         * Заражение стартует только после реального
         * завершения повторного удара.
         */
        CinematicApocalypseWorldManager.beginDestruction(
                session.level
        );
    }

    /**
     * Перемещает отдельные блоки по вращающемуся сферическому массиву.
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
                    session.centerX + 0.5D + rotatedX,
                    y + piece.offsetY,
                    session.centerZ + 0.5D + rotatedZ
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
                    3,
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
                        1,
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

        session.pieces.clear();
    }

    public static void stop(ServerLevel level) {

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