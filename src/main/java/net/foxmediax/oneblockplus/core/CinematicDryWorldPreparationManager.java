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

public final class CinematicDryWorldPreparationManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    /*
     * Совпадает с областью принудительной загрузки
     * в CinematicWorldBuildManager.
     */
    private static final int CHUNK_LOAD_RADIUS = 88;

    /*
     * Новые загружаемые чанки очищаются,
     * пока находятся в области сцены.
     */
    private static final int BACKGROUND_CLEANUP_RADIUS = 3000;

    /*
     * Полная проверка одной колонки выполняется
     * от нижней до верхней границы измерения.
     */
    private static final int CHUNKS_PER_TICK = 1;

    private static final long BACKGROUND_RADIUS_SQUARED =
            (long) BACKGROUND_CLEANUP_RADIUS
                    * BACKGROUND_CLEANUP_RADIUS;

    private static final Map<
            ResourceKey<Level>,
            CleanupSession
            > SESSIONS = new HashMap<>();

    private static final ArrayDeque<ChunkCoordinate> BACKGROUND_QUEUE =
            new ArrayDeque<>();

    private static final Set<Long> BACKGROUND_KEYS =
            new HashSet<>();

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

    private static final class CleanupSession {

        private final ServerLevel level;

        private final ArrayDeque<ChunkCoordinate> pending =
                new ArrayDeque<>();

        private final Set<Long> scheduled =
                new HashSet<>();

        private final List<Runnable> callbacks =
                new ArrayList<>();

        private int cleanedChunks;

        private int removedWaterBlocks;

        private CleanupSession(ServerLevel level) {
            this.level = level;
        }

        private void enqueue(ChunkCoordinate coordinate) {

            if (scheduled.add(coordinate.key())) {
                pending.addLast(coordinate);
            }
        }
    }

    private record CleanupResult(
            int removedWaterBlocks
    ) {
    }

    private CinematicDryWorldPreparationManager() {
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
                CinematicDryWorldPreparationManager::tick
        );

        ServerChunkEvents.CHUNK_LOAD.register(
                CinematicDryWorldPreparationManager::onChunkLoad
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic dry-world preparation manager registered."
        );
    }

    /*
     * ==============================================
     * ЗАПУСК ОЧИСТКИ ПЕРЕД СТРОИТЕЛЬСТВОМ ДЕРЕВНИ
     * ==============================================
     */

    public static void prepareBeforeSettlement(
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

        CleanupSession session =
                SESSIONS.computeIfAbsent(
                        level.dimension(),
                        ignored -> new CleanupSession(level)
                );

        if (completion != null) {
            session.callbacks.add(completion);
        }

        /*
         * Переносим ранее замеченные чанки
         * в текущую сессию.
         */
        while (!BACKGROUND_QUEUE.isEmpty()) {

            ChunkCoordinate coordinate =
                    BACKGROUND_QUEUE.removeFirst();

            BACKGROUND_KEYS.remove(
                    coordinate.key()
            );

            session.enqueue(coordinate);
        }

        int minChunkX =
                Math.floorDiv(
                        CENTER_X - CHUNK_LOAD_RADIUS,
                        16
                );

        int maxChunkX =
                Math.floorDiv(
                        CENTER_X + CHUNK_LOAD_RADIUS,
                        16
                );

        int minChunkZ =
                Math.floorDiv(
                        CENTER_Z - CHUNK_LOAD_RADIUS,
                        16
                );

        int maxChunkZ =
                Math.floorDiv(
                        CENTER_Z + CHUNK_LOAD_RADIUS,
                        16
                );

        int found = 0;

        /*
         * Проверяем только тот диапазон, который
         * уже принудительно загрузил генератор сцены.
         *
         * Новые чанки здесь не создаются.
         */
        for (int chunkX = minChunkX;
             chunkX <= maxChunkX;
             chunkX++) {

            for (int chunkZ = minChunkZ;
                 chunkZ <= maxChunkZ;
                 chunkZ++) {

                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }

                session.enqueue(
                        new ChunkCoordinate(
                                chunkX,
                                chunkZ
                        )
                );

                found++;
            }
        }

        OneBlockPlus.LOGGER.info(
                "Cinematic dry-world cleanup started before settlement construction. Loaded chunks queued: {}. Radius: {} blocks.",
                found,
                BACKGROUND_CLEANUP_RADIUS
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
                chunkZ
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

            session.enqueue(coordinate);

        } else {

            enqueueBackground(coordinate);
        }
    }

    private static void enqueueBackground(
            ChunkCoordinate coordinate
    ) {

        if (BACKGROUND_KEYS.add(coordinate.key())) {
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

            cleanPendingChunks(session);

            if (!session.pending.isEmpty()) {
                continue;
            }

            iterator.remove();

            OneBlockPlus.LOGGER.info(
                    "Cinematic dry-world preparation completed. Cleaned chunks: {}. Removed water blocks: {}.",
                    session.cleanedChunks,
                    session.removedWaterBlocks
            );

            runCallbacks(session);
        }

        processBackgroundQueue();
    }

    /*
     * ==============================================
     * ПОЭТАПНАЯ ОЧИСТКА ЧАНКОВ
     * ==============================================
     */

    private static void cleanPendingChunks(
            CleanupSession session
    ) {

        int processed = 0;

        while (processed < CHUNKS_PER_TICK
                && !session.pending.isEmpty()) {

            ChunkCoordinate coordinate =
                    session.pending.removeFirst();

            if (!session.level.hasChunk(
                    coordinate.x,
                    coordinate.z
            )) {
                continue;
            }

            processed++;

            try {

                CleanupResult result =
                        cleanChunk(
                                session.level,
                                coordinate
                        );

                session.cleanedChunks++;

                session.removedWaterBlocks +=
                        result.removedWaterBlocks();

                if (session.cleanedChunks % 16 == 0) {

                    OneBlockPlus.LOGGER.info(
                            "Cinematic dry-world cleanup progress: {} chunks processed, {} water blocks removed.",
                            session.cleanedChunks,
                            session.removedWaterBlocks
                    );
                }

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Could not clean cinematic chunk {}, {}.",
                        coordinate.x,
                        coordinate.z,
                        exception
                );
            }
        }
    }

    /*
     * ==============================================
     * ФОНОВАЯ ОЧИСТКА
     * ==============================================
     */

    private static void processBackgroundQueue() {

        ServerLevel level = watchedLevel;

        if (level == null
                || SESSIONS.containsKey(level.dimension())
                || BACKGROUND_QUEUE.isEmpty()) {
            return;
        }

        int processed = 0;

        while (processed < CHUNKS_PER_TICK
                && !BACKGROUND_QUEUE.isEmpty()) {

            ChunkCoordinate coordinate =
                    BACKGROUND_QUEUE.removeFirst();

            BACKGROUND_KEYS.remove(
                    coordinate.key()
            );

            if (!level.hasChunk(
                    coordinate.x,
                    coordinate.z
            )) {
                continue;
            }

            try {

                cleanChunk(
                        level,
                        coordinate
                );

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Background cinematic dry-world cleanup failed for chunk {}, {}.",
                        coordinate.x,
                        coordinate.z,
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
            int chunkZ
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

        return dx * dx + dz * dz
                <= BACKGROUND_RADIUS_SQUARED;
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

        int minX = chunk.x * 16;
        int minZ = chunk.z * 16;

        int minY = level.getMinY();
        int maxY = level.getMaxY();

        int removedWater = 0;

        BlockPos.MutableBlockPos position =
                new BlockPos.MutableBlockPos();

        /*
         * Не используем Heightmap:
         * вода может находиться в подземных пещерах
         * и ниже поверхности океана.
         */
        for (int x = minX; x < minX + 16; x++) {

            for (int z = minZ; z < minZ + 16; z++) {

                for (int y = minY; y < maxY; y++) {

                    position.set(x, y, z);

                    BlockState state =
                            level.getBlockState(position);

                    if (state.isAir()) {
                        continue;
                    }

                    /*
                     * Сначала удаляем воду
                     * из waterlogged-блоков.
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
                     * Затем удаляем обычную воду:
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
                removedWater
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

                callback.run();

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Cinematic dry-world completion callback failed.",
                        exception
                );
            }
        }

        session.callbacks.clear();
    }
}