package net.foxmediax.oneblockplus.core;

import net.foxmediax.oneblockplus.core.vfx.Vfx;
import net.foxmediax.oneblockplus.core.vfx.ShapeSpec;
import net.foxmediax.oneblockplus.core.vfx.Easings;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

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
import java.util.Map;
import java.util.Random;

public final class CinematicBedrockSkyfallManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int SPAWN_INTERVAL_TICKS = 48;
    private static final int LIGHTNING_INTERVAL_TICKS = 36;

    private static final int MAX_ACTIVE_CLUSTERS = 2;

    private static final int FALL_TICKS = 48;

    private static final String CLUSTER_TAG =
            "oneblockplus_cinematic_small_bedrock";

    private static final double[][] PIECE_OFFSETS = {
            {0.0D, 0.0D, 0.0D},
            {0.65D, 0.0D, 0.0D},
            {-0.65D, 0.0D, 0.0D},
            {0.0D, 0.0D, 0.65D},
            {0.0D, 0.0D, -0.65D},
            {0.0D, 0.55D, 0.0D}
    };

    private static final Map<
            ResourceKey<Level>,
            SkyfallSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicBedrockSkyfallManager() {
    }

    private static final class MiniCluster {

        private final Vec3 start;
        private final Vec3 target;

        private final List<Display.BlockDisplay> pieces =
                new ArrayList<>();

        private int age;

        private MiniCluster(
                Vec3 start,
                Vec3 target
        ) {

            this.start = start;
            this.target = target;
        }
    }

    private static final class SkyfallSession {

        private final ServerLevel level;

        private final Random random =
                new Random();

        private final List<MiniCluster> clusters =
                new ArrayList<>();

        private int age;

        private SkyfallSession(ServerLevel level) {
            this.level = level;
        }
    }

    private static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicBedrockSkyfallManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock skyfall manager registered."
        );
    }

    /**
     * Запускает небольшие падающие скопления.
     */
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
                new SkyfallSession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Small cinematic bedrock skyfalls started."
        );
    }

    private static void tick(MinecraftServer server) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                SkyfallSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            SkyfallSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                removeAllClusters(session);

                iterator.remove();

                continue;
            }

            session.age++;

            if (session.age % SPAWN_INTERVAL_TICKS == 0
                    && session.clusters.size() < MAX_ACTIVE_CLUSTERS) {

                spawnCluster(session);
            }

            if (session.age % LIGHTNING_INTERVAL_TICKS == 0) {
                spawnSkyLightning(session);
            }

            Iterator<MiniCluster> clusterIterator =
                    session.clusters.iterator();

            while (clusterIterator.hasNext()) {

                MiniCluster cluster =
                        clusterIterator.next();

                updateCluster(session, cluster);

                if (cluster.age >= FALL_TICKS) {

                    impact(session, cluster);

                    removeCluster(cluster);

                    clusterIterator.remove();
                }
            }
        }
    }

    /**
     * Создаёт небольшое бедроковое скопление высоко над деревней.
     */
    private static void spawnCluster(
            SkyfallSession session
    ) {

        ServerLevel level =
                session.level;

        int x =
                CENTER_X + session.random.nextInt(61) - 30;

        int z =
                CENTER_Z + session.random.nextInt(61) - 30;

        if (!level.hasChunk(
                Math.floorDiv(x, 16),
                Math.floorDiv(z, 16)
        )) {

            x = CENTER_X;
            z = CENTER_Z;
        }

        int surfaceY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        x,
                        z
                );

        Vec3 target =
                new Vec3(
                        x + 0.5D,
                        surfaceY + 0.15D,
                        z + 0.5D
                );

        Vec3 start =
                new Vec3(
                        target.x,
                        surfaceY + 42.0D
                                + session.random.nextInt(14),
                        target.z
                );

        MiniCluster cluster =
                new MiniCluster(
                        start,
                        target
                );

        for (double[] offset : PIECE_OFFSETS) {

            Display.BlockDisplay display =
                    new Display.BlockDisplay(
                            EntityType.BLOCK_DISPLAY,
                            level
                    );

            display.setBlockState(
                    Blocks.BEDROCK.defaultBlockState()
            );

            display.setPos(
                    start.x + offset[0],
                    start.y + offset[1],
                    start.z + offset[2]
            );

            display.setNoGravity(true);

            display.addTag(CLUSTER_TAG);

            if (!level.addFreshEntity(display)) {

                display.discard();

                continue;
            }

            cluster.pieces.add(display);
        }

        if (cluster.pieces.isEmpty()) {
            return;
        }

        session.clusters.add(cluster);

        Vfx.emitter()
                .shape(ShapeSpec.sphere(1.0F))
                .count(28)
                .lifetime(28)
                .speed(0.10F)
                .size(0.14F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0xD6F1FF,
                        0xFFFFFF
                )
                .play(
                        level,
                        start
                );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                start,
                12,
                0.8D,
                0.8D,
                0.8D,
                0.08D
        );
    }

    /**
     * Плавно опускает группу блоков к поверхности.
     */
    private static void updateCluster(
            SkyfallSession session,
            MiniCluster cluster
    ) {

        cluster.age++;

        double progress =
                Math.clamp(
                        cluster.age / (double) FALL_TICKS,
                        0.0D,
                        1.0D
                );

        double eased =
                progress * progress
                        * (3.0D - 2.0D * progress);

        Vec3 center =
                cluster.start.lerp(
                        cluster.target,
                        eased
                );

        double rotation =
                cluster.age * 0.075D;

        double cos =
                Math.cos(rotation);

        double sin =
                Math.sin(rotation);

        for (int i = 0; i < cluster.pieces.size(); i++) {

            Display.BlockDisplay display =
                    cluster.pieces.get(i);

            if (display.isRemoved()) {
                continue;
            }

            double[] offset =
                    PIECE_OFFSETS[i];

            double x =
                    offset[0] * cos
                            - offset[2] * sin;

            double z =
                    offset[0] * sin
                            + offset[2] * cos;

            display.setPos(
                    center.x + x,
                    center.y + offset[1],
                    center.z + z
            );

            display.setYRot(
                    (float) Math.toDegrees(rotation)
            );

            display.needsSync = true;
        }

        if (cluster.age % 8 == 0) {

            Vfx.emitter()
                    .shape(ShapeSpec.sphere(0.35F))
                    .count(12)
                    .lifetime(20)
                    .speed(0.07F)
                    .size(0.10F, 0.0F, Easings.EASE_OUT_QUAD)
                    .gradient(
                            Easings.LINEAR,
                            0xC8F0FF,
                            0xFFFFFF
                    )
                    .play(
                            session.level,
                            center
                    );

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    center,
                    4,
                    0.35D,
                    0.35D,
                    0.35D,
                    0.07D
            );
        }
    }

    /**
     * Эффект касания земли без разрушения построек.
     */
    private static void impact(
            SkyfallSession session,
            MiniCluster cluster
    ) {

        Vec3 position =
                cluster.target;

        Vfx.emitter()
                .shape(ShapeSpec.sphere(1.2F))
                .count(38)
                .lifetime(26)
                .speed(0.16F)
                .size(0.16F, 0.0F, Easings.EASE_OUT_QUAD)
                .gradient(
                        Easings.LINEAR,
                        0xD5F5FF,
                        0xFFFFFF
                )
                .play(
                        session.level,
                        position
                );

        Vfx.dome(
                session.level,
                position,
                2.4F,
                0x9DEBFF,
                24
        );

        sendParticles(
                session.level,
                ColorParticleOption.create(
                        ParticleTypes.FLASH,
                        0xDDF7FF
                ),
                position,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendParticles(
                session.level,
                ParticleTypes.CLOUD,
                position,
                18,
                1.0D,
                0.3D,
                1.0D,
                0.08D
        );

        sendParticles(
                session.level,
                ParticleTypes.ELECTRIC_SPARK,
                position,
                24,
                0.9D,
                0.6D,
                0.9D,
                0.16D
        );
    }

    /**
     * Молния в небе.
     *
     * Используется визуальный Cascade Beam, а не настоящая
     * сущность LightningBolt, чтобы не поджигать деревню.
     */
    private static void spawnSkyLightning(
            SkyfallSession session
    ) {

        ServerLevel level =
                session.level;

        int x =
                CENTER_X + session.random.nextInt(57) - 28;

        int z =
                CENTER_Z + session.random.nextInt(57) - 28;

        if (!level.hasChunk(
                Math.floorDiv(x, 16),
                Math.floorDiv(z, 16)
        )) {
            return;
        }

        int surfaceY =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        x,
                        z
                );

        Vec3 from =
                new Vec3(
                        x + 0.5D,
                        surfaceY + 34.0D,
                        z + 0.5D
                );

        Vec3 to =
                new Vec3(
                        x + 2.5D,
                        surfaceY + 4.0D,
                        z - 1.5D
                );

        Vfx.beam()
                .color(0xE6F7FF)
                .width(0.14F)
                .arc(0.35F)
                .segments(16)
                .play(
                        level,
                        from,
                        to
                );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                from,
                18,
                0.8D,
                0.7D,
                0.8D,
                0.12D
        );
    }

    private static void removeCluster(
            MiniCluster cluster
    ) {

        for (Display.BlockDisplay piece : cluster.pieces) {

            if (!piece.isRemoved()) {
                piece.discard();
            }
        }

        cluster.pieces.clear();
    }

    private static void removeAllClusters(
            SkyfallSession session
    ) {

        for (MiniCluster cluster : session.clusters) {
            removeCluster(cluster);
        }

        session.clusters.clear();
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

    public static void stop(ServerLevel level) {

        SkyfallSession session =
                SESSIONS.remove(level.dimension());

        if (session == null) {
            return;
        }

        removeAllClusters(session);

        OneBlockPlus.LOGGER.info(
                "Small cinematic bedrock skyfalls stopped."
        );
    }
}