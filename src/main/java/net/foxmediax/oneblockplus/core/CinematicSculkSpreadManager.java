package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public final class CinematicSculkSpreadManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int SPREAD_RADIUS = 58;

    private static final int MAX_INFECTED_BLOCKS = 1600;

    private static final int BLOCKS_PER_TICK = 12;

    private static final int MAX_ATTEMPTS_PER_TICK = 96;

    private static final Map<
            ResourceKey<Level>,
            SculkSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicSculkSpreadManager() {
    }

    private static final class SculkSession {

        private final ServerLevel level;

        private final Queue<BlockPos> frontier =
                new ArrayDeque<>();

        private final Set<BlockPos> queued =
                new HashSet<>();

        private int infected;

        private SculkSession(
                ServerLevel level
        ) {

            this.level = level;
        }
    }

    public static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicSculkSpreadManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic sculk spread manager registered."
        );
    }

    /**
     * Запускает вторую волну заражения скалком.
     */
    public static void start(
            ServerLevel level
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        stop(level);

        SculkSession session =
                new SculkSession(level);

        /*
         * Начинаем распространение кольцом вокруг
         * центрального очага бедрокового заражения.
         *
         * Несколько стартовых точек позволяют создать
         * широкую волну, а не узкую дорожку.
         */
        int[][] seeds = {
                {8, 0},
                {-8, 0},
                {0, 8},
                {0, -8},
                {6, 6},
                {-6, 6},
                {6, -6},
                {-6, -6},
                {10, 4},
                {-10, 4},
                {10, -4},
                {-10, -4}
        };

        for (int[] seed : seeds) {

            int x =
                    CENTER_X + seed[0];

            int z =
                    CENTER_Z + seed[1];

            int surfaceY =
                    level.getHeight(
                            Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            x,
                            z
                    );

            BlockPos position =
                    new BlockPos(
                            x,
                            surfaceY - 1,
                            z
                    ).immutable();

            if (session.queued.add(position)) {
                session.frontier.add(position);
            }
        }

        if (session.frontier.isEmpty()) {
            return;
        }

        SESSIONS.put(
                level.dimension(),
                session
        );

        Vec3 center =
                new Vec3(
                        CENTER_X + 0.5D,
                        level.getHeight(
                                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                CENTER_X,
                                CENTER_Z
                        ),
                        CENTER_Z + 0.5D
                );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                center,
                85,
                2.0D,
                1.0D,
                2.0D,
                0.2D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                center,
                50,
                2.0D,
                1.0D,
                2.0D,
                0.15D
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic sculk infection started."
        );
    }

    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                SculkSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            SculkSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()
                    || session.infected >= MAX_INFECTED_BLOCKS
                    || session.frontier.isEmpty()) {

                OneBlockPlus.LOGGER.info(
                        "Cinematic sculk spread finished. Replaced blocks: {}.",
                        session.infected
                );

                iterator.remove();

                continue;
            }

            spreadBatch(session);
        }
    }

    private static void spreadBatch(
            SculkSession session
    ) {

        int changedThisTick = 0;

        int attempts = 0;

        while (changedThisTick < BLOCKS_PER_TICK
                && attempts < MAX_ATTEMPTS_PER_TICK
                && !session.frontier.isEmpty()
                && session.infected < MAX_INFECTED_BLOCKS) {

            attempts++;

            BlockPos position =
                    session.frontier.poll();

            if (position == null) {
                break;
            }

            if (!isInsideArea(position)) {
                continue;
            }

            if (!infectBlock(session, position)) {
                continue;
            }

            changedThisTick++;
        }
    }

    private static boolean infectBlock(
            SculkSession session,
            BlockPos position
    ) {

        BlockState oldState =
                session.level.getBlockState(position);

        if (!isInfectable(
                session.level,
                position,
                oldState
        )) {
            return false;
        }

        boolean replaced =
                session.level.setBlock(
                        position,
                        Blocks.SCULK.defaultBlockState(),
                        3
                );

        if (!replaced) {
            return false;
        }

        session.infected++;

        Vec3 center =
                Vec3.atCenterOf(position);

        if (session.infected % 3 == 0) {

            sendParticles(
                    session.level,
                    ParticleTypes.PORTAL,
                    center,
                    4,
                    0.25D,
                    0.2D,
                    0.25D,
                    0.04D
            );
        }

        if (session.infected % 7 == 0) {

            sendParticles(
                    session.level,
                    ParticleTypes.ELECTRIC_SPARK,
                    center,
                    3,
                    0.2D,
                    0.25D,
                    0.2D,
                    0.06D
            );
        }

        enqueueNeighbors(
                session,
                position
        );

        return true;
    }

    private static boolean isInfectable(
            ServerLevel level,
            BlockPos position,
            BlockState state
    ) {

        if (state.isAir()) {
            return false;
        }

        if (!state.getFluidState().isEmpty()) {
            return false;
        }

        if (state.is(Blocks.BEDROCK)
                || state.is(Blocks.SCULK)
                || state.is(Blocks.BARRIER)
                || state.is(Blocks.STRUCTURE_VOID)) {

            return false;
        }

        if (level.getBlockEntity(position) != null) {
            return false;
        }

        return true;
    }

    private static boolean isInsideArea(
            BlockPos position
    ) {

        double dx =
                position.getX() - CENTER_X;

        double dz =
                position.getZ() - CENTER_Z;

        return dx * dx + dz * dz
                <= SPREAD_RADIUS * SPREAD_RADIUS;
    }

    /**
     * Соседние позиции на той же поверхности.
     *
     * Равнинное измерение имеет постоянную высоту,
     * поэтому волна хорошо расходится по горизонтали.
     */
    private static void enqueueNeighbors(
            SculkSession session,
            BlockPos position
    ) {

        enqueue(
                session,
                position.offset(1, 0, 0)
        );

        enqueue(
                session,
                position.offset(-1, 0, 0)
        );

        enqueue(
                session,
                position.offset(0, 0, 1)
        );

        enqueue(
                session,
                position.offset(0, 0, -1)
        );
    }

    private static void enqueue(
            SculkSession session,
            BlockPos position
    ) {

        BlockPos immutable =
                position.immutable();

        if (!isInsideArea(immutable)) {
            return;
        }

        if (session.queued.add(immutable)) {
            session.frontier.add(immutable);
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

    public static void stop(
            ServerLevel level
    ) {

        SculkSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session != null) {

            OneBlockPlus.LOGGER.info(
                    "Cinematic sculk spread stopped. Replaced blocks: {}.",
                    session.infected
            );
        }
    }
}