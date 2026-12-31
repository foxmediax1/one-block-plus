package net.foxmediax.oneblockplus.core;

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
     * Радиус предварительной подготовки.
     *
     * Он совпадает с областью, которую загружает
     * CinematicWorldBuildManager.
     *
     * Полная очистка радиусом 3000 блоков
     * выполняется отдельно перед запуском камеры.
     */
    private static final int CHUNK_LOAD_RADIUS = 88;

    /*
     * Количество чанков, очищаемых за один серверный тик.
     *
     * Очередь ограничена областью подготовки,
     * поэтому не должна бесконечно расширяться.
     */
    private static final int CHUNKS_PER_TICK = 2;

    private static final Map<
            ResourceKey<Level>,
            CleanupSession
            > SESSIONS = new HashMap<>();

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

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic dry-world preparation manager registered."
        );
    }

    /*
     * ==============================================
     * ЗАПУСК ПРЕДВАРИТЕЛЬНОЙ ОЧИСТКИ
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

        CleanupSession session =
                SESSIONS.computeIfAbsent(
                        level.dimension(),
                        ignored -> new CleanupSession(level)
                );

        if (completion != null) {
            session.callbacks.add(completion);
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
         * Очищаем только уже загруженные чанки
         * в области будущей деревни.
         *
         * Не загружаем новые чанки.
         * Не добавляем чанки из радиуса 3000 блоков.
         */
        for (int chunkX = minChunkX;
             chunkX <= maxChunkX;
             chunkX++) {

            for (int chunkZ = minChunkZ;
                 chunkZ <= maxChunkZ;
                 chunkZ++) {

                if (!level.hasChunk(
                        chunkX,
                        chunkZ
                )) {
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
                "Cinematic settlement dry cleanup queued. Loaded chunks: {}. Area radius: {} blocks.",
                found,
                CHUNK_LOAD_RADIUS
        );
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
     * ПРОВЕРКА КООРДИНАТ
     * ==============================================
     */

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
                chunk.x * 16;

        int minZ =
                chunk.z * 16;

        int minY =
                level.getMinY();

        int maxY =
                level.getMaxY();

        int removedWater = 0;

        BlockPos.MutableBlockPos position =
                new BlockPos.MutableBlockPos();

        /*
         * Проверяется вся высота измерения.
         *
         * Heightmap не используется:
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
                     * Удаляем воду из waterlogged-блоков,
                     * сохраняя сами блоки.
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