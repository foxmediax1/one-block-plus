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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class CinematicWaterCleanupManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int CHUNK_LOAD_RADIUS = 88;

    private static final int CHUNKS_PER_TICK = 3;

    private static final Map<
            ResourceKey<Level>,
            CleanupSession
            > SESSIONS = new HashMap<>();

    private static final ThreadLocal<Boolean> CAMERA_START_BYPASS =
            ThreadLocal.withInitial(() -> false);

    private static boolean registered;

    private CinematicWaterCleanupManager() {
    }

    private record ChunkCoordinate(
            int x,
            int z
    ) {
    }

    private record ChunkCleanupResult(
            int removedWaterBlocks,
            int removedStructureBlocks
    ) {
    }

    private static final class CleanupSession {

        private final ServerLevel level;

        private final List<ChunkCoordinate> chunks =
                new ArrayList<>();

        private final List<Runnable> callbacks =
                new ArrayList<>();

        private int chunkIndex;

        private int removedWaterBlocks;

        private int removedStructureBlocks;

        private int cleanedChunks;

        private CleanupSession(ServerLevel level) {

            this.level = level;
        }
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

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic world cleanup manager registered."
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

        for (int chunkX = minChunkX;
             chunkX <= maxChunkX;
             chunkX++) {

            for (int chunkZ = minChunkZ;
                 chunkZ <= maxChunkZ;
                 chunkZ++) {

                session.chunks.add(
                        new ChunkCoordinate(
                                chunkX,
                                chunkZ
                        )
                );
            }
        }

        SESSIONS.put(
                level.dimension(),
                session
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic water and structure cleanup started. Chunks: {}.",
                session.chunks.size()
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

            int processed = 0;

            while (processed < CHUNKS_PER_TICK
                    && session.chunkIndex < session.chunks.size()) {

                ChunkCoordinate chunk =
                        session.chunks.get(
                                session.chunkIndex++
                        );

                processed++;

                if (!session.level.hasChunk(
                        chunk.x(),
                        chunk.z()
                )) {
                    continue;
                }

                try {

                    ChunkCleanupResult result =
                            cleanChunk(
                                    session.level,
                                    chunk
                            );

                    session.removedWaterBlocks +=
                            result.removedWaterBlocks();

                    session.removedStructureBlocks +=
                            result.removedStructureBlocks();

                    session.cleanedChunks++;

                } catch (RuntimeException exception) {

                    OneBlockPlus.LOGGER.error(
                            "Could not clean cinematic chunk {}, {}.",
                            chunk.x(),
                            chunk.z(),
                            exception
                    );
                }
            }

            if (session.chunkIndex < session.chunks.size()) {
                continue;
            }

            iterator.remove();

            OneBlockPlus.LOGGER.info(
                    "Cinematic cleanup completed. Chunks: {}, removed water blocks: {}, removed structure helper blocks: {}.",
                    session.cleanedChunks,
                    session.removedWaterBlocks,
                    session.removedStructureBlocks
            );

            runCallbacks(session);
        }
    }

    /*
     * ==============================================
     * ОЧИСТКА ОДНОГО ЧАНКА
     * ==============================================
     */

    private static ChunkCleanupResult cleanChunk(
            ServerLevel level,
            ChunkCoordinate chunk
    ) {

        int minX =
                chunk.x() * 16;

        int minZ =
                chunk.z() * 16;

        int removedWater = 0;
        int removedStructure = 0;

        int minY =
                level.getMinY();

        int maxY =
                level.getMaxY();

        BlockPos.MutableBlockPos position =
                new BlockPos.MutableBlockPos();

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
                     * Удаляем все служебные блоки структур
                     * по всей высоте и во всех подготовленных чанках.
                     */
                    if (state.is(Blocks.STRUCTURE_BLOCK)
                            || state.is(Blocks.JIGSAW)
                            || state.is(Blocks.STRUCTURE_VOID)) {

                        if (level.setBlock(
                                position,
                                Blocks.AIR.defaultBlockState(),
                                2
                        )) {

                            removedStructure++;
                        }

                        continue;
                    }

                    if (!state.getFluidState().is(FluidTags.WATER)) {
                        continue;
                    }

                    BlockState replacement;

                    /*
                     * Waterlogged-блоки сохраняем,
                     * но убираем из них воду.
                     */
                    if (state.hasProperty(
                            BlockStateProperties.WATERLOGGED
                    ) && state.getValue(
                            BlockStateProperties.WATERLOGGED
                    )) {

                        replacement =
                                state.setValue(
                                        BlockStateProperties.WATERLOGGED,
                                        false
                                );

                    } else {

                        replacement =
                                Blocks.AIR.defaultBlockState();
                    }

                    if (level.setBlock(
                            position,
                            replacement,
                            2
                    )) {

                        removedWater++;
                    }
                }
            }
        }

        return new ChunkCleanupResult(
                removedWater,
                removedStructure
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
                        "Cinematic camera start callback failed after cleanup.",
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