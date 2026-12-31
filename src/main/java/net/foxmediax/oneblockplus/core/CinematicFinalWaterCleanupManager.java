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

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CinematicFinalWaterCleanupManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int CLEANUP_RADIUS = 3000;
    private static final int PRIORITY_RADIUS = 256;

    /*
     * За один серверный тик проверяем ограниченное
     * количество координат чанков.
     */
    private static final int SCAN_BUDGET_PER_TICK = 4096;

    /*
     * Один чанк полностью очищается за отдельный тик.
     */
    private static final int CLEAN_CHUNKS_PER_TICK = 1;

    private static final int BACKGROUND_CHUNKS_PER_TICK = 1;

    private static final int MAX_CHUNK_ATTEMPTS = 3;

    private static final long CLEANUP_RADIUS_SQUARED =
            (long) CLEANUP_RADIUS * CLEANUP_RADIUS;

    private static final long PRIORITY_RADIUS_SQUARED =
            (long) PRIORITY_RADIUS * PRIORITY_RADIUS;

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

    private static final int TOTAL_SCAN_COORDINATES =
            PRIORITY_SCAN_TOTAL + FULL_SCAN_TOTAL;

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

    /*
     * Снимки состояния доступны клиентскому экрану загрузки.
     */
    private static volatile boolean runningSnapshot;

    private static volatile boolean completedSnapshot;

    private static volatile float progressSnapshot;

    private record ChunkCoordinate(
            int x,
            int z
    ) {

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

        private final Map<Long, Integer> attempts =
                new HashMap<>();

        private final List<Runnable> callbacks =
                new ArrayList<>();

        private int scanIndex;

        private boolean scanningPriority = true;

        private boolean fullScanComplete;

        private int cleanedChunks;

        private int removedWater;

        private int removedStructures;

        private int failedChunks;

        private CleanupSession(ServerLevel level) {
            this.level = level;
        }
    }

    private CinematicFinalWaterCleanupManager() {
    }

    /*
     * ==============================================
     * СОСТОЯНИЕ ДЛЯ ЭКРАНА ЗАГРУЗКИ
     * ==============================================
     */

    public static boolean isRunning() {
        return runningSnapshot;
    }

    public static boolean isComplete() {
        return completedSnapshot;
    }

    public static float getProgress() {
        return progressSnapshot;
    }

    /**
     * Сбрасывает состояние индикатора перед новой кат-сценой.
     *
     * Активную очистку этот метод не прерывает.
     */
    public static void resetForNextRun() {

        if (runningSnapshot) {
            return;
        }

        completedSnapshot = false;
        progressSnapshot = 0.0F;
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
                CinematicFinalWaterCleanupManager::tick
        );

        ServerChunkEvents.CHUNK_LOAD.register(
                CinematicFinalWaterCleanupManager::onChunkLoad
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic final full-height water cleanup manager registered."
        );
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

        runningSnapshot = true;
        completedSnapshot = false;
        progressSnapshot = 0.0F;

        /*
         * Переносим чанки, которые были загружены
         * после регистрации обработчика, но до начала сессии.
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
                "Final cinematic water cleanup started. Radius: {} blocks. Priority radius: {} blocks. Full vertical scan enabled.",
                CLEANUP_RADIUS,
                PRIORITY_RADIUS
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

        var position =
                chunk.getPos();

        ChunkCoordinate coordinate =
                new ChunkCoordinate(
                        position.x(),
                        position.z()
                );

        if (!chunkIntersectsRadius(
                coordinate.x(),
                coordinate.z(),
                CLEANUP_RADIUS_SQUARED
        )) {
            return;
        }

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
     * СЕРВЕРНЫЙ ЦИКЛ
     * ==============================================
     */

    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                CleanupSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            CleanupSession session =
                    iterator.next().getValue();

            scanLoadedChunks(session);

            cleanPendingChunks(session);

            updateProgressSnapshot(session);

            if (!session.fullScanComplete
                    || !session.pending.isEmpty()) {
                continue;
            }

            iterator.remove();

            runningSnapshot = false;
            completedSnapshot = true;
            progressSnapshot = 1.0F;

            OneBlockPlus.LOGGER.info(
                    "Final cinematic water cleanup completed. Chunks: {}, removed water blocks: {}, removed structure helpers: {}, failed chunks: {}.",
                    session.cleanedChunks,
                    session.removedWater,
                    session.removedStructures,
                    session.failedChunks
            );

            runCallbacks(session);
        }

        processBackgroundQueue();
    }

    /*
     * ==============================================
     * ПРОГРЕСС
     * ==============================================
     */

    private static void updateProgressSnapshot(
            CleanupSession session
    ) {

        long scanDone;

        if (session.fullScanComplete) {

            scanDone = TOTAL_SCAN_COORDINATES;

        } else if (session.scanningPriority) {

            scanDone = session.scanIndex;

        } else {

            scanDone =
                    PRIORITY_SCAN_TOTAL
                            + session.scanIndex;
        }

        float scanProgress =
                scanDone / (float) Math.max(
                        1,
                        TOTAL_SCAN_COORDINATES
                );

        int scheduled =
                session.scheduledChunks.size();

        float cleanupProgress =
                scheduled <= 0
                        ? 0.0F
                        : session.cleanedChunks / (float) scheduled;

        /*
         * 20% — поиск загруженных чанков.
         * 80% — фактическое удаление блоков.
         */
        float combined =
                scanProgress * 0.20F
                        + cleanupProgress * 0.80F;

        if (session.fullScanComplete
                && session.pending.isEmpty()) {

            combined = 1.0F;
        }

        combined =
                Math.max(
                        0.0F,
                        Math.min(1.0F, combined)
                );

        /*
         * Отображаемый прогресс не движется назад,
         * даже если во время сканирования добавился новый чанк.
         */
        progressSnapshot =
                Math.max(
                        progressSnapshot,
                        combined
                );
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
             * Не создаём новые чанки ради очистки.
             * Проверяем только существующие загруженные.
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
                    chunk.x(),
                    chunk.z()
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

                session.attempts.remove(
                        chunk.key()
                );

            } catch (RuntimeException exception) {

                int attempts =
                        session.attempts.merge(
                                chunk.key(),
                                1,
                                Integer::sum
                        );

                if (attempts < MAX_CHUNK_ATTEMPTS) {

                    session.pending.addLast(chunk);

                    OneBlockPlus.LOGGER.warn(
                            "Retrying cinematic water cleanup for chunk {}, {}. Attempt {}.",
                            chunk.x(),
                            chunk.z(),
                            attempts + 1
                    );

                } else {

                    session.failedChunks++;

                    OneBlockPlus.LOGGER.error(
                            "Could not fully clean cinematic chunk {}, {} after {} attempts.",
                            chunk.x(),
                            chunk.z(),
                            MAX_CHUNK_ATTEMPTS,
                            exception
                    );
                }
            }
        }
    }

    /*
     * ==============================================
     * ФОНОВАЯ ОЧИСТКА НОВЫХ ЧАНКОВ
     * ==============================================
     */

    private static void processBackgroundQueue() {

        ServerLevel level =
                watchedLevel;

        if (level == null
                || SESSIONS.containsKey(level.dimension())
                || BACKGROUND_QUEUE.isEmpty()) {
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
                    chunk.x(),
                    chunk.z()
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
                        chunk.x(),
                        chunk.z(),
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

        int minX =
                chunkX * 16;

        int minZ =
                chunkZ * 16;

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

        long dx =
                nearestX - CENTER_X;

        long dz =
                nearestZ - CENTER_Z;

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
     * ПОЛНАЯ ОЧИСТКА ОДНОГО ЧАНКА
     * ==============================================
     */

    private static CleanupResult cleanChunk(
            ServerLevel level,
            ChunkCoordinate chunk
    ) {

        int minX =
                chunk.x() * 16;

        int minZ =
                chunk.z() * 16;

        int minY =
                level.getMinY();

        int maxY =
                level.getMaxY();

        int removedWater = 0;
        int removedStructures = 0;

        BlockPos.MutableBlockPos position =
                new BlockPos.MutableBlockPos();

        /*
         * Проверяется вся высота измерения.
         *
         * Heightmap намеренно не используется:
         * вода может находиться в подземных пещерах,
         * под океанским дном и в полностью затопленных шахтах.
         */
        for (int x = minX; x < minX + 16; x++) {

            for (int z = minZ; z < minZ + 16; z++) {

                long dx =
                        x - CENTER_X;

                long dz =
                        z - CENTER_Z;

                if (dx * dx + dz * dz
                        > CLEANUP_RADIUS_SQUARED) {
                    continue;
                }

                for (int y = minY; y < maxY; y++) {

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
                     * Удаляем воду из waterlogged-блоков,
                     * сохраняя сам блок.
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
                     * Удаляем обычную воду:
                     * источники, потоки и пузырьковые колонны.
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
     * CALLBACK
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
                        "Cinematic camera callback failed after water cleanup.",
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