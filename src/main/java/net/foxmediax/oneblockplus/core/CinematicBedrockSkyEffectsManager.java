package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class CinematicBedrockSkyEffectsManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final String MAIN_CLUSTER_TAG =
            "oneblockplus_cinematic_bedrock_cluster";

    private static final String SATELLITE_TAG =
            "oneblockplus_cinematic_bedrock_satellite";

    private static final int SATELLITE_INTERVAL_MIN = 42;
    private static final int SATELLITE_INTERVAL_MAX = 62;

    private static final int LIGHTNING_INTERVAL_MIN = 38;
    private static final int LIGHTNING_INTERVAL_MAX = 58;

    private static final int SATELLITE_FALL_TICKS_MIN = 38;
    private static final int SATELLITE_FALL_TICKS_MAX = 56;

    private static final double MAIN_SPHERE_RADIUS = 3.7D;

    private static final double GOLDEN_ANGLE =
            Math.PI * (3.0D - Math.sqrt(5.0D));

    private static final Map<
            ResourceKey<Level>,
            SkySession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    /*
     * Этот обработчик регистрируется отдельно,
     * после того как обнаружено основное скопление.
     *
     * Благодаря этому он выполняется после обновления
     * BlockDisplay в CinematicBedrockClusterManager.
     */
    private static boolean sphereOverrideRegistered;

    private CinematicBedrockSkyEffectsManager() {
    }

    private static final class SatellitePiece {

        private final Display.BlockDisplay display;

        private final double offsetX;
        private final double offsetY;
        private final double offsetZ;

        private SatellitePiece(
                Display.BlockDisplay display,
                double offsetX,
                double offsetY,
                double offsetZ
        ) {

            this.display = display;

            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.offsetZ = offsetZ;
        }
    }

    private static final class FallingCluster {

        private final double centerX;
        private final double centerZ;

        private final double startY;
        private final double targetY;

        private final int durationTicks;

        private final List<SatellitePiece> pieces =
                new ArrayList<>();

        private int age;

        private FallingCluster(
                double centerX,
                double centerZ,
                double startY,
                double targetY,
                int durationTicks
        ) {

            this.centerX = centerX;
            this.centerZ = centerZ;

            this.startY = startY;
            this.targetY = targetY;

            this.durationTicks = durationTicks;
        }
    }

    private static final class SkySession {

        private final ServerLevel level;

        private final List<FallingCluster> fallingClusters =
                new ArrayList<>();

        private int age;

        private int nextSatelliteTick;
        private int nextLightningTick;

        private boolean mainClusterDetected;

        private SkySession(ServerLevel level) {

            this.level = level;

            this.nextSatelliteTick = 8;
            this.nextLightningTick = 18;
        }
    }

    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        register();

        stop(level);

        SESSIONS.put(
                level.dimension(),
                new SkySession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock sky effects started. Waiting for the main cluster."
        );
    }

    private static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicBedrockSkyEffectsManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock sky effects manager registered."
        );
    }

    private static void registerSphereOverride() {

        if (sphereOverrideRegistered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicBedrockSkyEffectsManager::applySphereShape
        );

        sphereOverrideRegistered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic spherical bedrock cluster renderer registered."
        );
    }

    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                SkySession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            SkySession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                discardSatelliteClusters(session);

                iterator.remove();

                continue;
            }

            session.age++;

            List<Display.BlockDisplay> mainCluster =
                    findMainCluster(session.level);

            if (mainCluster.size() >= 20
                    && !session.mainClusterDetected) {

                session.mainClusterDetected = true;

                registerSphereOverride();

                OneBlockPlus.LOGGER.info(
                        "Main bedrock cluster detected. Pieces: {}.",
                        mainCluster.size()
                );
            }

            if (!session.mainClusterDetected) {
                continue;
            }

            if (session.age >= session.nextSatelliteTick) {

                spawnSatelliteCluster(session);

                session.nextSatelliteTick =
                        session.age
                                + SATELLITE_INTERVAL_MIN
                                + session.level.getRandom().nextInt(
                                SATELLITE_INTERVAL_MAX
                                        - SATELLITE_INTERVAL_MIN
                        );
            }

            if (session.age >= session.nextLightningTick) {

                spawnSkyLightning(session);

                session.nextLightningTick =
                        session.age
                                + LIGHTNING_INTERVAL_MIN
                                + session.level.getRandom().nextInt(
                                LIGHTNING_INTERVAL_MAX
                                        - LIGHTNING_INTERVAL_MIN
                        );
            }

            updateSatelliteClusters(session);
        }
    }

    /**
     * Находит только блоки основного скопления,
     * не затрагивая другие BlockDisplay в сцене.
     */
    private static List<Display.BlockDisplay> findMainCluster(
            ServerLevel level
    ) {

        AABB searchArea =
                new AABB(
                        CENTER_X - 22.0D,
                        level.getMinY(),
                        CENTER_Z - 22.0D,
                        CENTER_X + 22.0D,
                        level.getMaxY(),
                        CENTER_Z + 22.0D
                );

        List<Display.BlockDisplay> pieces =
                level.getEntitiesOfClass(
                        Display.BlockDisplay.class,
                        searchArea,
                        display -> display.entityTags().contains(
                                MAIN_CLUSTER_TAG
                        )
                );

        pieces.sort(
                Comparator.comparingInt(
                        Entity::getId
                )
        );

        return pieces;
    }

    /**
     * Превращает расположение отдельных BlockDisplay
     * в объёмную сферу.
     *
     * Число блоков остаётся таким, какое создал
     * CinematicBedrockClusterManager.
     */
    private static void applySphereShape(
            MinecraftServer server
    ) {

        for (SkySession session : SESSIONS.values()) {

            if (!session.mainClusterDetected) {
                continue;
            }

            List<Display.BlockDisplay> pieces =
                    findMainCluster(session.level);

            if (pieces.size() < 20) {
                continue;
            }

            shapeMainCluster(
                    session,
                    pieces
            );
        }
    }

    private static void shapeMainCluster(
            SkySession session,
            List<Display.BlockDisplay> pieces
    ) {

        double centerX = 0.0D;
        double centerY = 0.0D;
        double centerZ = 0.0D;

        for (Display.BlockDisplay piece : pieces) {

            centerX += piece.getX();
            centerY += piece.getY();
            centerZ += piece.getZ();
        }

        double count =
                pieces.size();

        centerX /= count;
        centerY /= count;
        centerZ /= count;

        double rotation =
                session.age * 0.008D;

        double cos =
                Math.cos(rotation);

        double sin =
                Math.sin(rotation);

        for (int i = 0; i < pieces.size(); i++) {

            Display.BlockDisplay display =
                    pieces.get(i);

            double ratio =
                    (i + 0.5D) / pieces.size();

            /*
             * Равномерно распределяем точки по объёму шара,
             * а не по трём плоским слоям.
             */
            double vertical =
                    1.0D - 2.0D * ratio;

            double horizontal =
                    Math.sqrt(
                            Math.max(
                                    0.0D,
                                    1.0D - vertical * vertical
                            )
                    );

            double radial =
                    MAIN_SPHERE_RADIUS
                            * Math.cbrt(ratio);

            double polar =
                    GOLDEN_ANGLE * i;

            double localX =
                    radial
                            * horizontal
                            * Math.cos(polar);

            double localY =
                    radial * vertical;

            double localZ =
                    radial
                            * horizontal
                            * Math.sin(polar);

            double rotatedX =
                    localX * cos
                            - localZ * sin;

            double rotatedZ =
                    localX * sin
                            + localZ * cos;

            display.setPos(
                    centerX + rotatedX,
                    centerY + localY,
                    centerZ + rotatedZ
            );

            display.setYRot(
                    (float) Math.toDegrees(
                            rotation + polar
                    )
            );

            display.setXRot(
                    (float) (
                            Math.sin(
                                    session.age * 0.025D + i * 0.2D
                            ) * 5.0D
                    )
            );

            display.needsSync = true;
        }

        emitSphereAura(
                session,
                new Vec3(
                        centerX,
                        centerY,
                        centerZ
                )
        );
    }

    /**
     * Постоянное энергетическое свечение вокруг сферы.
     */
    private static void emitSphereAura(
            SkySession session,
            Vec3 center
    ) {

        if (session.age % 3 != 0) {
            return;
        }

        double angleOffset =
                session.age * 0.09D;

        for (int i = 0; i < 8; i++) {

            double angle =
                    angleOffset
                            + Math.PI * 2.0D * i / 8.0D;

            Vec3 position =
                    new Vec3(
                            center.x
                                    + Math.cos(angle) * 4.2D,
                            center.y
                                    + Math.sin(angle * 1.7D) * 2.1D,
                            center.z
                                    + Math.sin(angle) * 4.2D
                    );

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    position,
                    2,
                    0.08D,
                    0.08D,
                    0.08D,
                    0.05D
            );

            if (i % 2 == 0) {

                sendParticles(
                        session.level,
                        ParticleTypes.END_ROD,
                        position,
                        1,
                        0.04D,
                        0.06D,
                        0.04D,
                        0.015D
                );
            }
        }

        if (session.age % 15 == 0) {

            sendParticles(
                    session.level,
                    ParticleTypes.PORTAL,
                    center,
                    18,
                    2.4D,
                    2.4D,
                    2.4D,
                    0.1D
            );
        }
    }

    /**
     * Создаёт небольшое скопление из 3–6 блоков бедрока.
     */
    private static void spawnSatelliteCluster(
            SkySession session
    ) {

        ServerLevel level =
                session.level;

        var random =
                level.getRandom();

        for (int attempt = 0; attempt < 6; attempt++) {

            int x =
                    CENTER_X + random.nextInt(89) - 44;

            int z =
                    CENTER_Z + random.nextInt(89) - 44;

            int chunkX =
                    Math.floorDiv(x, 16);

            int chunkZ =
                    Math.floorDiv(z, 16);

            if (!level.hasChunk(chunkX, chunkZ)) {
                continue;
            }

            int targetY =
                    level.getHeight(
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            x,
                            z
                    );

            int duration =
                    SATELLITE_FALL_TICKS_MIN
                            + random.nextInt(
                            SATELLITE_FALL_TICKS_MAX
                                    - SATELLITE_FALL_TICKS_MIN
                    );

            double startY =
                    Math.min(
                            level.getMaxY() - 12.0D,
                            targetY + 32.0D + random.nextInt(20)
                    );

            FallingCluster cluster =
                    new FallingCluster(
                            x + 0.5D,
                            z + 0.5D,
                            startY,
                            targetY,
                            duration
                    );

            double[][] offsets = {
                    {0.0D, 0.0D, 0.0D},
                    {-0.8D, -0.2D, 0.2D},
                    {0.8D, 0.2D, 0.1D},
                    {0.1D, -0.5D, 0.8D},
                    {-0.2D, 0.5D, -0.8D},
                    {0.6D, 0.7D, -0.5D}
            };

            int pieceCount =
                    3 + random.nextInt(4);

            for (int i = 0; i < pieceCount; i++) {

                double[] offset =
                        offsets[i];

                Display.BlockDisplay display =
                        new Display.BlockDisplay(
                                EntityType.BLOCK_DISPLAY,
                                level
                        );

                display.setBlockState(
                        Blocks.BEDROCK.defaultBlockState()
                );

                display.setPos(
                        cluster.centerX + offset[0],
                        cluster.startY + offset[1],
                        cluster.centerZ + offset[2]
                );

                display.setNoGravity(true);

                display.addTag(SATELLITE_TAG);

                if (!level.addFreshEntity(display)) {

                    display.discard();

                    continue;
                }

                cluster.pieces.add(
                        new SatellitePiece(
                                display,
                                offset[0],
                                offset[1],
                                offset[2]
                        )
                );
            }

            if (cluster.pieces.isEmpty()) {
                continue;
            }

            session.fallingClusters.add(cluster);

            Vec3 spawnPosition =
                    new Vec3(
                            cluster.centerX,
                            cluster.startY,
                            cluster.centerZ
                    );

            sendParticles(
                    level,
                    ParticleTypes.ASH,
                    spawnPosition,
                    14,
                    1.0D,
                    0.8D,
                    1.0D,
                    0.025D
            );

            sendParticles(
                    level,
                    ParticleTypes.PORTAL,
                    spawnPosition,
                    12,
                    0.8D,
                    0.8D,
                    0.8D,
                    0.12D
            );

            sendParticles(
                    level,
                    ParticleTypes.ELECTRIC_SPARK,
                    spawnPosition,
                    10,
                    0.8D,
                    0.6D,
                    0.8D,
                    0.1D
            );

            return;
        }
    }

    private static void updateSatelliteClusters(
            SkySession session
    ) {

        Iterator<FallingCluster> iterator =
                session.fallingClusters.iterator();

        while (iterator.hasNext()) {

            FallingCluster cluster =
                    iterator.next();

            cluster.age++;

            double progress =
                    Math.clamp(
                            cluster.age
                                    / (double) cluster.durationTicks,
                            0.0D,
                            1.0D
                    );

            double eased =
                    progress * progress
                            * (3.0D - 2.0D * progress);

            double y =
                    cluster.startY
                            + (cluster.targetY - cluster.startY)
                            * eased;

            double driftX =
                    Math.sin(progress * Math.PI) * 0.85D;

            double driftZ =
                    Math.cos(progress * Math.PI) * 0.65D;

            double rotation =
                    cluster.age * 0.13D;

            for (SatellitePiece piece : cluster.pieces) {

                if (piece.display.isRemoved()) {
                    continue;
                }

                double rotatedX =
                        piece.offsetX * Math.cos(rotation)
                                - piece.offsetZ * Math.sin(rotation);

                double rotatedZ =
                        piece.offsetX * Math.sin(rotation)
                                + piece.offsetZ * Math.cos(rotation);

                piece.display.setPos(
                        cluster.centerX
                                + driftX
                                + rotatedX,
                        y + piece.offsetY,
                        cluster.centerZ
                                + driftZ
                                + rotatedZ
                );

                piece.display.setYRot(
                        (float) Math.toDegrees(rotation)
                );

                piece.display.needsSync = true;
            }

            if (cluster.age % 2 == 0) {

                Vec3 trailPosition =
                        new Vec3(
                                cluster.centerX + driftX,
                                y + 0.5D,
                                cluster.centerZ + driftZ
                        );

                sendParticles(
                        session.level,
                        ParticleTypes.ASH,
                        trailPosition,
                        4,
                        0.35D,
                        0.25D,
                        0.35D,
                        0.025D
                );

                sendParticles(
                        session.level,
                        ParticleTypes.SOUL_FIRE_FLAME,
                        trailPosition,
                        2,
                        0.3D,
                        0.25D,
                        0.3D,
                        0.035D
                );

                sendParticles(
                        session.level,
                        ParticleTypes.ELECTRIC_SPARK,
                        trailPosition,
                        2,
                        0.3D,
                        0.25D,
                        0.3D,
                        0.08D
                );
            }

            if (progress >= 1.0D) {

                createSatelliteImpact(
                        session.level,
                        cluster
                );

                iterator.remove();
            }
        }
    }

    private static void createSatelliteImpact(
            ServerLevel level,
            FallingCluster cluster
    ) {

        Vec3 position =
                new Vec3(
                        cluster.centerX,
                        cluster.targetY,
                        cluster.centerZ
                );

        sendParticles(
                level,
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xA8D9FF
                ),
                position,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendParticles(
                level,
                ParticleTypes.CLOUD,
                position,
                22,
                1.4D,
                0.7D,
                1.4D,
                0.12D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                position,
                20,
                1.2D,
                0.7D,
                1.2D,
                0.18D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                position,
                16,
                1.0D,
                0.7D,
                1.0D,
                0.12D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                position,
                9,
                0.9D,
                0.8D,
                0.9D,
                0.08D
        );

        for (SatellitePiece piece : cluster.pieces) {

            if (!piece.display.isRemoved()) {
                piece.display.discard();
            }
        }
    }

    /**
     * Создаёт молнию высоко над деревней.
     *
     * Она визуальная: не поджигает блоки и не наносит урон.
     */
    private static void spawnSkyLightning(
            SkySession session
    ) {

        ServerLevel level =
                session.level;

        var random =
                level.getRandom();

        for (int attempt = 0; attempt < 8; attempt++) {

            int x =
                    CENTER_X + random.nextInt(105) - 52;

            int z =
                    CENTER_Z + random.nextInt(105) - 52;

            if (!level.hasChunk(
                    Math.floorDiv(x, 16),
                    Math.floorDiv(z, 16)
            )) {
                continue;
            }

            int surfaceY =
                    level.getHeight(
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            x,
                            z
                    );

            int lightningY =
                    Math.min(
                            level.getMaxY() - 2,
                            surfaceY + 14 + random.nextInt(18)
                    );

            LightningBolt lightning =
                    new LightningBolt(
                            EntityType.LIGHTNING_BOLT,
                            level
                    );

            lightning.setVisualOnly(true);

            lightning.setPos(
                    x + 0.5D,
                    lightningY,
                    z + 0.5D
            );

            level.addFreshEntity(lightning);

            sendParticles(
                    level,
                    ParticleTypes.ELECTRIC_SPARK,
                    new Vec3(
                            x + 0.5D,
                            lightningY,
                            z + 0.5D
                    ),
                    12,
                    1.0D,
                    1.5D,
                    1.0D,
                    0.1D
            );

            return;
        }
    }

    private static void discardSatelliteClusters(
            SkySession session
    ) {

        for (FallingCluster cluster : session.fallingClusters) {

            for (SatellitePiece piece : cluster.pieces) {

                if (!piece.display.isRemoved()) {
                    piece.display.discard();
                }
            }
        }

        session.fallingClusters.clear();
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

    public static void stop(
            ServerLevel level
    ) {

        SkySession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session == null) {
            return;
        }

        discardSatelliteClusters(session);

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock sky effects stopped."
        );
    }
}