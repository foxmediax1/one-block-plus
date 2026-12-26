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

import java.util.BitSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

public final class CinematicSculkSpreadManager {

    /*
     * Границы 144 чанков,
     * подготавливаемых CinematicWorldBuildManager.
     *
     * X: от -112 до 79.
     * Z: от -96 до 95.
     */
    private static final int MIN_X = -112;
    private static final int MAX_X = 79;

    private static final int MIN_Z = -96;
    private static final int MAX_Z = 95;

    private static final int WORLD_WIDTH =
            MAX_X - MIN_X + 1;

    private static final int WORLD_DEPTH =
            MAX_Z - MIN_Z + 1;

    /*
     * Глубина и высота заражения относительно поверхности.
     *
     * Это позволяет поглощать не только верхний слой,
     * но и склоны, стены, дома и часть подземного рельефа.
     */
    private static final int SURFACE_DEPTH = 16;
    private static final int SURFACE_HEIGHT = 24;

    /*
     * Количество слоёв в каждой вертикальной колонке.
     */
    private static final int VERTICAL_RANGE =
            SURFACE_DEPTH + SURFACE_HEIGHT + 1;

    /*
     * Общее количество адресуемых блоков.
     */
    private static final int TOTAL_POSITIONS =
            WORLD_WIDTH * WORLD_DEPTH * VERTICAL_RANGE;

    /*
     * Производительность обработки.
     */
    private static final int BLOCKS_PER_TICK = 6_000;
    private static final int MAX_ATTEMPTS_PER_TICK = 24_000;

    private static final int PARTICLE_INTERVAL = 512;

    private static final Map<
            ResourceKey<Level>,
            SculkSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicSculkSpreadManager() {
    }

    private static final class SculkSession {

        private final ServerLevel level;

        /*
         * Высоты всех колонок кешируются один раз.
         */
        private final int[] surfaceHeights =
                new int[WORLD_WIDTH * WORLD_DEPTH];

        /*
         * Компактная очередь.
         *
         * Индекс хранится как:
         * columnIndex * VERTICAL_RANGE + layer.
         */
        private final int[] frontier =
                new int[TOTAL_POSITIONS];

        /*
         * BitSet предотвращает повторное добавление
         * одной и той же позиции.
         */
        private final BitSet queued =
                new BitSet(TOTAL_POSITIONS);

        private int frontierHead;
        private int frontierTail;

        private int infected;

        private SculkSession(
                ServerLevel level
        ) {

            this.level = level;

            cacheSurfaceHeights();
        }

        /**
         * Сохраняет высоту поверхности каждой колонки.
         */
        private void cacheSurfaceHeights() {

            for (int x = MIN_X; x <= MAX_X; x++) {

                for (int z = MIN_Z; z <= MAX_Z; z++) {

                    int columnIndex =
                            getColumnIndex(x, z);

                    surfaceHeights[columnIndex] =
                            level.getHeight(
                                    Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                    x,
                                    z
                            );
                }
            }
        }

        private int getSurfaceY(
                int x,
                int z
        ) {

            return surfaceHeights[
                    getColumnIndex(x, z)
                    ];
        }

        private int getColumnIndex(
                int x,
                int z
        ) {

            return (x - MIN_X) * WORLD_DEPTH
                    + (z - MIN_Z);
        }

        /**
         * Добавляет позицию в очередь только один раз.
         */
        private void enqueue(
                int index
        ) {

            if (index < 0 || index >= TOTAL_POSITIONS) {
                return;
            }

            if (queued.get(index)) {
                return;
            }

            if (frontierTail >= frontier.length) {
                return;
            }

            queued.set(index);

            frontier[frontierTail++] = index;
        }

        /**
         * Добавляет все соседние позиции.
         */
        private void enqueueNeighbors(
                int index
        ) {

            int columnIndex =
                    index / VERTICAL_RANGE;

            int layer =
                    index % VERTICAL_RANGE;

            int x =
                    MIN_X + columnIndex / WORLD_DEPTH;

            int z =
                    MIN_Z + columnIndex % WORLD_DEPTH;

            for (int dx = -1; dx <= 1; dx++) {

                for (int dy = -1; dy <= 1; dy++) {

                    for (int dz = -1; dz <= 1; dz++) {

                        if (dx == 0 && dy == 0 && dz == 0) {
                            continue;
                        }

                        int nextX = x + dx;
                        int nextZ = z + dz;
                        int nextLayer = layer + dy;

                        if (nextX < MIN_X || nextX > MAX_X
                                || nextZ < MIN_Z || nextZ > MAX_Z
                                || nextLayer < 0
                                || nextLayer >= VERTICAL_RANGE) {

                            continue;
                        }

                        int nextColumnIndex =
                                getColumnIndex(
                                        nextX,
                                        nextZ
                                );

                        int nextIndex =
                                nextColumnIndex * VERTICAL_RANGE
                                        + nextLayer;

                        enqueue(nextIndex);
                    }
                }
            }
        }

        /**
         * Преобразует индекс очереди в координату Minecraft.
         */
        private BlockPos getBlockPosition(
                int index
        ) {

            int columnIndex =
                    index / VERTICAL_RANGE;

            int layer =
                    index % VERTICAL_RANGE;

            int x =
                    MIN_X + columnIndex / WORLD_DEPTH;

            int z =
                    MIN_Z + columnIndex % WORLD_DEPTH;

            int surfaceY =
                    surfaceHeights[columnIndex];

            int y =
                    surfaceY - SURFACE_DEPTH + layer;

            return new BlockPos(x, y, z);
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
     * Запускает вторую волну заражения
     * по всей подготовленной области.
     */
    public static void start(
            ServerLevel level
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "Sculk spread cancelled: wrong dimension."
            );

            return;
        }

        stop(level);

        SculkSession session =
                new SculkSession(level);

        /*
         * Начальная волна формируется по каждой колонке.
         * Это гарантирует покрытие всей поверхности,
         * даже если отдельные склоны не соединены блоками.
         */
        int startingPoints = 0;

        for (int x = MIN_X; x <= MAX_X; x++) {

            for (int z = MIN_Z; z <= MAX_Z; z++) {

                int surfaceY =
                        session.getSurfaceY(x, z);

                int columnIndex =
                        session.getColumnIndex(x, z);

                /*
                 * Верхний блок поверхности находится
                 * на один блок ниже высоты heightmap.
                 */
                int layer =
                        SURFACE_DEPTH - 1;

                int index =
                        columnIndex * VERTICAL_RANGE
                                + layer;

                session.enqueue(index);

                startingPoints++;
            }
        }

        if (session.frontierTail == 0) {

            OneBlockPlus.LOGGER.warn(
                    "Sculk spread has no valid starting positions."
            );

            return;
        }

        SESSIONS.put(
                level.dimension(),
                session
        );

        Vec3 center =
                new Vec3(
                        -17.5D,
                        session.getSurfaceY(-18, 0),
                        0.5D
                );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                center,
                100,
                3.0D,
                1.5D,
                3.0D,
                0.2D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                center,
                60,
                3.0D,
                1.5D,
                3.0D,
                0.15D
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic full-world sculk infection started. Initial surface points: {}. Total addressable positions: {}.",
                startingPoints,
                TOTAL_POSITIONS
        );
    }

    /**
     * Главный серверный цикл.
     */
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

            if (session.level.players().isEmpty()) {

                iterator.remove();

                continue;
            }

            if (session.frontierHead >= session.frontierTail) {

                OneBlockPlus.LOGGER.info(
                        "Cinematic full-world sculk spread finished. Replaced blocks: {}.",
                        session.infected
                );

                iterator.remove();

                continue;
            }

            spreadBatch(session);
        }
    }

    /**
     * Обрабатывает одну порцию блоков.
     */
    private static void spreadBatch(
            SculkSession session
    ) {

        int changedThisTick = 0;
        int attempts = 0;

        while (changedThisTick < BLOCKS_PER_TICK
                && attempts < MAX_ATTEMPTS_PER_TICK
                && session.frontierHead < session.frontierTail) {

            attempts++;

            int index =
                    session.frontier[
                            session.frontierHead++
                            ];

            BlockPos position =
                    session.getBlockPosition(index);

            if (!infectBlock(
                    session,
                    position
            )) {
                continue;
            }

            changedThisTick++;

            session.enqueueNeighbors(index);
        }

        if (session.frontierHead >= session.frontierTail) {

            OneBlockPlus.LOGGER.info(
                    "Cinematic sculk wave reached its end. Replaced blocks: {}.",
                    session.infected
            );
        }
    }

    /**
     * Заменяет блок скалком.
     */
    private static boolean infectBlock(
            SculkSession session,
            BlockPos position
    ) {

        ServerLevel level =
                session.level;

        BlockState oldState =
                level.getBlockState(position);

        if (!isInfectable(
                level,
                position,
                oldState
        )) {

            return false;
        }

        boolean replaced =
                level.setBlock(
                        position,
                        Blocks.SCULK.defaultBlockState(),
                        3
                );

        if (!replaced) {
            return false;
        }

        session.infected++;

        if (session.infected % PARTICLE_INTERVAL == 0) {

            Vec3 center =
                    Vec3.atCenterOf(position);

            sendParticles(
                    level,
                    ParticleTypes.PORTAL,
                    center,
                    12,
                    0.7D,
                    0.4D,
                    0.7D,
                    0.08D
            );

            sendParticles(
                    level,
                    ParticleTypes.ELECTRIC_SPARK,
                    center,
                    8,
                    0.5D,
                    0.4D,
                    0.5D,
                    0.06D
            );
        }

        return true;
    }

    /**
     * Проверяет, можно ли заменить блок.
     *
     * Вода и бедрок разрешены для заражения.
     */
    private static boolean isInfectable(
            ServerLevel level,
            BlockPos position,
            BlockState state
    ) {

        if (state.isAir()) {
            return false;
        }

        if (state.is(Blocks.SCULK)
                || state.is(Blocks.BARRIER)
                || state.is(Blocks.STRUCTURE_VOID)) {

            return false;
        }

        /*
         * Сохраняем контейнеры и блоки с BlockEntity.
         */
        if (level.getBlockEntity(position) != null) {
            return false;
        }

        return true;
    }

    /**
     * Отправляет частицы игрокам измерения.
     */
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

    /**
     * Останавливает распространение.
     */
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

            session.frontierHead = 0;
            session.frontierTail = 0;
            session.queued.clear();
        }
    }
}