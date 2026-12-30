package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CinematicWaterCleanupManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int CLEANUP_RADIUS = 3000;

    /*
     * Сначала очищаем область, в которой находится деревня
     * и проходит основная часть маршрута камеры.
     */
    private static final int PRIORITY_RADIUS = 256;

    private static final long CLEANUP_RADIUS_SQUARED =
            (long) CLEANUP_RADIUS * CLEANUP_RADIUS;

    private static final long PRIORITY_RADIUS_SQUARED =
            (long) PRIORITY_RADIUS * PRIORITY_RADIUS;

    /*
     * Полная область очистки.
     */
    private static final int MIN_CHUNK_X =
            Math.floorDiv(
                    CENTER_X - CLEANUP_RADIUS,
                    16
            );

    private static final int MAX_CHUNK_X =
            Math.floorDiv(
                    CENTER_X + CLEANUP_RADIUS,
                    16
            );

    private static final int MIN_CHUNK_Z =
            Math.floorDiv(
                    CENTER_Z - CLEANUP_RADIUS,
                    16
            );

    private static final int MAX_CHUNK_Z =
            Math.floorDiv(
                    CENTER_Z + CLEANUP_RADIUS,
                    16
            );

    private static final int FULL_CHUNKS_Z =
            MAX_CHUNK_Z - MIN_CHUNK_Z + 1;

    private static final int FULL_SCAN_TOTAL =
            (MAX_CHUNK_X - MIN_CHUNK_X + 1)
                    * FULL_CHUNKS_Z;

    /*
     * Приоритетная область.
     */
    private static final int PRIORITY_MIN_CHUNK_X =
            Math.floorDiv(
                    CENTER_X - PRIORITY_RADIUS,
                    16
            );

    private static final int PRIORITY_MAX_CHUNK_X =
            Math.floorDiv(
                    CENTER_X + PRIORITY_RADIUS,
                    16
            );

    private static final int PRIORITY_MIN_CHUNK_Z =
            Math.floorDiv(
                    CENTER_Z - PRIORITY_RADIUS,
                    16
            );

    private static final int PRIORITY_MAX_CHUNK_Z =
            Math.floorDiv(
                    CENTER_Z + PRIORITY_RADIUS,
                    16
            );

    private static final int PRIORITY_CHUNKS_Z =
            PRIORITY_MAX_CHUNK_Z - PRIORITY_MIN_CHUNK_Z + 1;

    private static final int PRIORITY_SCAN_TOTAL =
            (PRIORITY_MAX_CHUNK_X - PRIORITY_MIN_CHUNK_X + 1)
                    * PRIORITY_CHUNKS_Z;

    /*
     * Проверяем ограниченное количество координат чанков
     * за один тик. Новые чанки не загружаются принудительно.
     */
    private static final int SCAN_BUDGET_PER_TICK = 4096;

    /*
     * Максимум один чанк за серверный тик.
     * Это предотвращает большие всплески нагрузки.
     */
    private static final int CLEAN_CHUNKS_PER_TICK = 1;

    private static final int BACKGROUND_CHUNKS_PER_TICK = 1;

    private static final Map<
            ResourceKey<Level>,
            CleanupSession
            > SESSIONS = new HashMap<>();

    private static final ArrayDeque<ChunkCoordinate> BACKGROUND_QUEUE =
            new ArrayDeque<>();

    private static final Set<Long> BACKGROUND_QUEUED =
            new HashSet<>();

    private static final ThreadLocal<Boolean> CAMERA_START_BYPASS =
            ThreadLocal.withInitial(() -> false);

    private static ServerLevel watchedLevel;

    private static boolean registered;

    private static final class ChunkCoordinate {

        private final int x;
        private final int z;

        private ChunkCoordinate(int x, int z) {
            this.x = x;
            this.z = z;
        }

        private long key() {
            return chunkKey(x, z);
        }
    }

    private record CleanupResult(
            int waterBlocks,
            int structureBlocks
    ) {
    }

    private static final class CleanupSession {

        private final ServerLevel level;

        private final ArrayDeque<ChunkCoordinate> pending =
                new ArrayDeque<>();

        private final Set<Long> scheduledChunks =
                new HashSet<>();

        private final List<Runnable> callbacks =
                new ArrayList<>();

        private int scanIndex;

        private boolean scanningPriority = true;

        private boolean fullScanComplete;

        private int cleanedChunks;

        private int removedWater;

        private int removedStructures;

        private CleanupSession(ServerLevel level) {
            this.level = level;
        }
    }

    private CinematicWaterCleanupManager() {
    }

    /*
     * ==============================================
     * РЕГИСТРАЦИЯ
     * ==============================================
     */

    private static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicWaterCleanupManager::tick
        );

        ServerChunkEvents.CHUNK_LOAD.register(
                CinematicWaterCleanupManager::onChunkLoad
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Optimized cinematic water cleanup manager registered."
        );
    }

    /*
     * ==============================================
     * НОВЫЕ ЗАГРУЖЕННЫЕ ЧАНКИ
     * ==============================================
     */

    private static void onChunkLoad(
            ServerLevel level,
            LevelChunk chunk,
            boolean generated
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        watchedLevel = level;

        var position = chunk.getPos();

        int chunkX = position.x();
        int chunkZ = position.z();

        if (!chunkIntersectsRadius(
                chunkX,
                chunkZ,
                CLEANUP_RADIUS_SQUARED
        )) {
            return;
        }

        ChunkCoordinate coordinate =
                new ChunkCoordinate(
                        chunkX,
                        chunkZ
                );

        CleanupSession session =
                SESSIONS.get(level.dimension());

        if (session != null) {

            enqueue(
                    session,
                    coordinate
            );

        } else {

            enqueueBackground(coordinate);
        }
    }

    private static void enqueue(
            CleanupSession session,
            ChunkCoordinate coordinate
    ) {

        if (session.scheduledChunks.add(coordinate.key())) {
            session.pending.addLast(coordinate);
        }
    }

    private static void enqueueBackground(
            ChunkCoordinate coordinate
    ) {

        if (BACKGROUND_QUEUED.add(coordinate.key())) {
            BACKGROUND_QUEUE.addLast(coordinate);
        }
    }

    /*
     * ==============================================
     * ЗАПУСК
     * ==============================================
     */

    public static void start(
            ServerLevel level,
            Runnable completion
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            if (completion != null) {
                completion.run();
            }

            return;
        }

        register();

        watchedLevel = level;

        CleanupSession existing =
                SESSIONS.get(level.dimension());

        if (existing != null) {

            if (completion != null) {
                existing.callbacks.add(completion);
            }

            return;
        }

        CleanupSession session =
                new CleanupSession(level);

        if (completion != null) {
            session.callbacks.add(completion);
        }

        SESSIONS.put(
                level.dimension(),
                session
        );

        /*
         * Переносим ранее замеченные чанки
         * в текущую сессию.
         */
        while (!BACKGROUND_QUEUE.isEmpty()) {

            ChunkCoordinate coordinate =
                    BACKGROUND_QUEUE.removeFirst();

            BACKGROUND_QUEUED.remove(
                    coordinate.key()
            );

            enqueue(
                    session,
                    coordinate
            );
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic water cleanup started. Radius: {} blocks. Priority radius: {} blocks. Cleanup runs in background.",
                CLEANUP_RADIUS,
                PRIORITY_RADIUS
        );
    }

    /*
     * ==============================================
     * СЕРВЕРНЫЙ ЦИКЛ
     * ==============================================
     */

    private static void tick(MinecraftServer server) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                CleanupSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            CleanupSession session =
                    iterator.next().getValue();

            /*
             * Сначала проверяются загруженные чанки
             * вокруг деревни, затем весь радиус.
             */
            scanLoadedChunks(session);

            /*
             * Очистка не блокирует запуск камеры.
             * За один тик обрабатывается максимум один чанк.
             */
            cleanPendingChunks(session);

            if (!session.fullScanComplete
                    || !session.pending.isEmpty()) {
                continue;
            }

            iterator.remove();

            OneBlockPlus.LOGGER.info(
                    "Cinematic cleanup completed. Chunks: {}, removed water: {}, removed structure helpers: {}.",
                    session.cleanedChunks,
                    session.removedWater,
                    session.removedStructures
            );

            runCallbacks(session);
        }

        processBackgroundQueue();
    }

    /*
     * ==============================================
     * ПОИСК УЖЕ ЗАГРУЖЕННЫХ ЧАНКОВ
     * ==============================================
     */

    private static void scanLoadedChunks(
            CleanupSession session
    ) {

        int scanned = 0;

        while (scanned < SCAN_BUDGET_PER_TICK
                && !session.fullScanComplete) {

            int minChunkX;
            int minChunkZ;
            int chunksZ;
            int scanTotal;

            if (session.scanningPriority) {

                minChunkX = PRIORITY_MIN_CHUNK_X;
                minChunkZ = PRIORITY_MIN_CHUNK_Z;
                chunksZ = PRIORITY_CHUNKS_Z;
                scanTotal = PRIORITY_SCAN_TOTAL;

            } else {

                minChunkX = MIN_CHUNK_X;
                minChunkZ = MIN_CHUNK_Z;
                chunksZ = FULL_CHUNKS_Z;
                scanTotal = FULL_SCAN_TOTAL;
            }

            /*
             * Приоритетная область уже проверена.
             * Переключаемся на оставшуюся часть радиуса.
             */
            if (session.scanIndex >= scanTotal) {

                if (session.scanningPriority) {

                    session.scanningPriority = false;
                    session.scanIndex = 0;

                    continue;
                }

                session.fullScanComplete = true;

                break;
            }

            int index =
                    session.scanIndex++;

            scanned++;

            int chunkX =
                    minChunkX + index / chunksZ;

            int chunkZ =
                    minChunkZ + index % chunksZ;

            if (!chunkIntersectsRadius(
                    chunkX,
                    chunkZ,
                    CLEANUP_RADIUS_SQUARED
            )) {
                continue;
            }

            /*
             * При полном проходе пропускаем чанки,
             * которые уже были проверены в приоритетной области.
             */
            if (!session.scanningPriority
                    && chunkIntersectsRadius(
                    chunkX,
                    chunkZ,
                    PRIORITY_RADIUS_SQUARED
            )) {

                continue;
            }

            /*
             * hasChunk проверяет наличие чанка,
             * не запуская его генерацию.
             */
            if (!session.level.hasChunk(
                    chunkX,
                    chunkZ
            )) {
                continue;
            }

            enqueue(
                    session,
                    new ChunkCoordinate(
                            chunkX,
                            chunkZ
                    )
            );
        }
    }

    /*
     * ==============================================
     * ОЧИСТКА ОЧЕРЕДИ
     * ==============================================
     */

    private static void cleanPendingChunks(
            CleanupSession session
    ) {

        int cleanedThisTick = 0;

        while (cleanedThisTick < CLEAN_CHUNKS_PER_TICK
                && !session.pending.isEmpty()) {

            ChunkCoordinate chunk =
                    session.pending.removeFirst();

            if (!session.level.hasChunk(
                    chunk.x,
                    chunk.z
            )) {
                continue;
            }

            cleanedThisTick++;

            try {

                CleanupResult result =
                        cleanChunk(
                                session.level,
                                chunk
                        );

                session.removedWater +=
                        result.waterBlocks();

                session.removedStructures +=
                        result.structureBlocks();

                session.cleanedChunks++;

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Could not clean cinematic chunk {}, {}.",
                        chunk.x,
                        chunk.z,
                        exception
                );
            }
        }
    }

    /*
     * ==============================================
     * ФОНОВАЯ ОЧИСТКА НОВЫХ ЧАНКОВ
     * ==============================================
     */

    private static void processBackgroundQueue() {

        ServerLevel level = watchedLevel;

        if (level == null
                || SESSIONS.containsKey(level.dimension())) {
            return;
        }

        int processed = 0;

        while (processed < BACKGROUND_CHUNKS_PER_TICK
                && !BACKGROUND_QUEUE.isEmpty()) {

            ChunkCoordinate chunk =
                    BACKGROUND_QUEUE.removeFirst();

            BACKGROUND_QUEUED.remove(
                    chunk.key()
            );

            if (!level.hasChunk(
                    chunk.x,
                    chunk.z
            )) {
                continue;
            }

            try {

                cleanChunk(
                        level,
                        chunk
                );

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Background cinematic water cleanup failed for chunk {}, {}.",
                        chunk.x,
                        chunk.z,
                        exception
                );
            }

            processed++;
        }
    }

    /*
     * ==============================================
     * ПРОВЕРКА РАДИУСА
     * ==============================================
     */

    private static boolean chunkIntersectsRadius(
            int chunkX,
            int chunkZ,
            long radiusSquared
    ) {

        int minX = chunkX * 16;
        int minZ = chunkZ * 16;

        int nearestX =
                Math.max(
                        minX,
                        Math.min(CENTER_X, minX + 15)
                );

        int nearestZ =
                Math.max(
                        minZ,
                        Math.min(CENTER_Z, minZ + 15)
                );

        long dx = nearestX - CENTER_X;
        long dz = nearestZ - CENTER_Z;

        return dx * dx + dz * dz <= radiusSquared;
    }

    private static long chunkKey(
            int x,
            int z
    ) {

        return ((long) x << 32)
                ^ (z & 0xFFFFFFFFL);
    }

    /*
     * ==============================================
     * ОЧИСТКА ОДНОГО ЧАНКА
     * ==============================================
     */

    private static CleanupResult cleanChunk(
            ServerLevel level,
            ChunkCoordinate chunk
    ) {

        int minX = chunk.x * 16;
        int minZ = chunk.z * 16;

        int removedWater = 0;
        int removedStructures = 0;

        int minWorldY = level.getMinY();
        int maxWorldY = level.getMaxY();

        BlockPos.MutableBlockPos position =
                new BlockPos.MutableBlockPos();

        for (int x = minX; x < minX + 16; x++) {

            for (int z = minZ; z < minZ + 16; z++) {

                long dx = x - CENTER_X;
                long dz = z - CENTER_Z;

                if (dx * dx + dz * dz
                        > CLEANUP_RADIUS_SQUARED) {
                    continue;
                }

                /*
                 * Высота твёрдой поверхности без воды.
                 */
                int groundY =
                        level.getHeight(
                                Heightmap.Types.OCEAN_FLOOR,
                                x,
                                z
                        );

                /*
                 * Верхняя граница блоков,
                 * включая воду.
                 */
                int worldSurfaceY =
                        level.getHeight(
                                Heightmap.Types.WORLD_SURFACE,
                                x,
                                z
                        );

                int motionSurfaceY =
                        level.getHeight(
                                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                x,
                                z
                        );

                /*
                 * Проверяем область от основания поверхности
                 * до верхней границы воды и растительности.
                 */
                int bottomY =
                        Math.max(
                                minWorldY,
                                Math.min(
                                        groundY,
                                        worldSurfaceY
                                ) - 2
                        );

                int topY =
                        Math.min(
                                maxWorldY - 1,
                                Math.max(
                                        worldSurfaceY,
                                        motionSurfaceY
                                ) + 3
                        );

                if (topY < bottomY) {
                    continue;
                }

                for (int y = bottomY; y <= topY; y++) {

                    position.set(x, y, z);

                    BlockState state =
                            level.getBlockState(position);

                    if (state.isAir()) {
                        continue;
                    }

                    /*
                     * Удаляем служебные блоки шаблонов.
                     */
                    if (state.is(Blocks.STRUCTURE_BLOCK)
                            || state.is(Blocks.JIGSAW)
                            || state.is(Blocks.STRUCTURE_VOID)) {

                        if (level.setBlock(
                                position,
                                Blocks.AIR.defaultBlockState(),
                                2
                        )) {

                            removedStructures++;
                        }

                        continue;
                    }

                    /*
                     * Удаляем воду из waterlogged-блоков.
                     */
                    if (state.hasProperty(
                            BlockStateProperties.WATERLOGGED
                    ) && state.getValue(
                            BlockStateProperties.WATERLOGGED
                    )) {

                        BlockState dryState =
                                state.setValue(
                                        BlockStateProperties.WATERLOGGED,
                                        false
                                );

                        if (level.setBlock(
                                position,
                                dryState,
                                2
                        )) {

                            removedWater++;
                        }

                        continue;
                    }

                    /*
                     * Удаляем обычную воду.
                     */
                    if (!state.getFluidState().is(FluidTags.WATER)) {
                        continue;
                    }

                    if (level.setBlock(
                            position,
                            Blocks.AIR.defaultBlockState(),
                            2
                    )) {

                        removedWater++;
                    }
                }
            }
        }

        return new CleanupResult(
                removedWater,
                removedStructures
        );
    }

    /*
     * ==============================================
     * ЗАВЕРШЕНИЕ И CALLBACK
     * ==============================================
     */

    private static void runCallbacks(
            CleanupSession session
    ) {

        for (Runnable callback : session.callbacks) {

            try {

                runWithCameraStartBypass(callback);

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Cinematic camera callback failed.",
                        exception
                );
            }
        }

        session.callbacks.clear();
    }

    /*
     * ==============================================
     * ЗАЩИТА ОТ ПОВТОРНОГО ПЕРЕХВАТА MIXIN
     * ==============================================
     */

    public static boolean isCameraStartBypassed() {
        return CAMERA_START_BYPASS.get();
    }

    public static void runWithCameraStartBypass(
            Runnable action
    ) {

        boolean previous =
                CAMERA_START_BYPASS.get();

        CAMERA_START_BYPASS.set(true);

        try {

            action.run();

        } finally {

            if (previous) {
                CAMERA_START_BYPASS.set(true);
            } else {
                CAMERA_START_BYPASS.remove();
            }
        }
    }
}