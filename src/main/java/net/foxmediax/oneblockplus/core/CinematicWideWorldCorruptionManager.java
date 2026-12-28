package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Постепенно покрывает всю область 64 x 64 чанка бедроком и скалком.
 * Не использует огромную BFS-очередь: обрабатывает чанки по одному пакету.
 */
public final class CinematicWideWorldCorruptionManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int MIN_CHUNK_X = -33;
    private static final int MAX_CHUNK_X = 30;
    private static final int MIN_CHUNK_Z = -31;
    private static final int MAX_CHUNK_Z = 32;

    private static final int CHUNKS_PER_TICK = 8;

    private static final Map<ResourceKey<Level>, SpreadSession> BEDROCK_SESSIONS =
            new HashMap<>();

    private static final Map<ResourceKey<Level>, SpreadSession> SCULK_SESSIONS =
            new HashMap<>();

    private static boolean registered;

    private static final List<ChunkCoordinate> ORDERED_CHUNKS =
            createChunkOrder();

    private CinematicWideWorldCorruptionManager() {
    }

    private enum WaveType {
        BEDROCK,
        SCULK
    }

    private record ChunkCoordinate(int x, int z) {
    }

    private static final class SpreadSession {

        private final ServerLevel level;
        private final WaveType type;

        private int chunkIndex;
        private long changedBlocks;

        private SpreadSession(
                ServerLevel level,
                WaveType type
        ) {
            this.level = level;
            this.type = type;
        }
    }

    private static List<ChunkCoordinate> createChunkOrder() {
        List<ChunkCoordinate> chunks =
                new ArrayList<>(64 * 64);

        for (int x = MIN_CHUNK_X; x <= MAX_CHUNK_X; x++) {
            for (int z = MIN_CHUNK_Z; z <= MAX_CHUNK_Z; z++) {
                chunks.add(new ChunkCoordinate(x, z));
            }
        }

        int centerChunkX = Math.floorDiv(CENTER_X, 16);
        int centerChunkZ = Math.floorDiv(CENTER_Z, 16);

        chunks.sort(Comparator.comparingLong(chunk -> {
            long dx = chunk.x() - centerChunkX;
            long dz = chunk.z() - centerChunkZ;

            return dx * dx + dz * dz;
        }));

        return List.copyOf(chunks);
    }

    private static void register() {
        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicWideWorldCorruptionManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic wide world corruption manager registered."
        );
    }

    public static void startBedrock(ServerLevel level) {
        startWave(level, WaveType.BEDROCK);
    }

    public static void startSculk(ServerLevel level) {
        startWave(level, WaveType.SCULK);
    }

    private static void startWave(
            ServerLevel level,
            WaveType type
    ) {
        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            OneBlockPlus.LOGGER.warn(
                    "Wide corruption cancelled: wrong dimension."
            );

            return;
        }

        register();

        Map<ResourceKey<Level>, SpreadSession> sessions =
                sessions(type);

        ResourceKey<Level> dimension =
                level.dimension();

        if (sessions.containsKey(dimension)) {
            return;
        }

        sessions.put(
                dimension,
                new SpreadSession(level, type)
        );

        OneBlockPlus.LOGGER.info(
                "Wide {} wave started. Chunks: {}.",
                type.name().toLowerCase(),
                ORDERED_CHUNKS.size()
        );
    }

    private static void tick(MinecraftServer server) {
        processSessions(BEDROCK_SESSIONS);
        processSessions(SCULK_SESSIONS);
    }

    private static void processSessions(
            Map<ResourceKey<Level>, SpreadSession> sessions
    ) {
        Iterator<Map.Entry<ResourceKey<Level>, SpreadSession>> iterator =
                sessions.entrySet().iterator();

        while (iterator.hasNext()) {
            SpreadSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {
                iterator.remove();
                continue;
            }

            int processed = 0;

            while (session.chunkIndex < ORDERED_CHUNKS.size()
                    && processed < CHUNKS_PER_TICK) {

                ChunkCoordinate chunk =
                        ORDERED_CHUNKS.get(session.chunkIndex++);

                spreadChunk(session, chunk);
                processed++;
            }

            if (session.chunkIndex >= ORDERED_CHUNKS.size()) {
                OneBlockPlus.LOGGER.info(
                        "Wide {} wave completed. Changed blocks: {}.",
                        session.type.name().toLowerCase(),
                        session.changedBlocks
                );

                iterator.remove();
            }
        }
    }

    private static void spreadChunk(
            SpreadSession session,
            ChunkCoordinate chunk
    ) {
        ServerLevel level = session.level;

        int minX = chunk.x() * 16;
        int minZ = chunk.z() * 16;

        level.getChunkAt(new BlockPos(
                minX + 8,
                Math.max(level.getMinY() + 1, level.getSeaLevel()),
                minZ + 8
        ));

        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {

                int surfaceY =
                        CinematicWorldSurfaceCache.getSurfaceY(
                                level,
                                x,
                                z
                        );

                int topY = surfaceY - 1;

                if (topY - 1 <= level.getMinY()
                        || topY >= level.getMaxY()) {
                    continue;
                }

                if (session.type == WaveType.BEDROCK) {
                    boolean lowerChanged = level.setBlock(
                            new BlockPos(x, topY - 1, z),
                            Blocks.BEDROCK.defaultBlockState(),
                            2
                    );

                    boolean upperChanged = level.setBlock(
                            new BlockPos(x, topY, z),
                            Blocks.BEDROCK.defaultBlockState(),
                            2
                    );

                    if (lowerChanged) {
                        session.changedBlocks++;
                    }

                    if (upperChanged) {
                        session.changedBlocks++;
                    }
                } else {
                    if (isSculkVein(x, z)) {
                        boolean changed = level.setBlock(
                                new BlockPos(x, topY, z),
                                Blocks.SCULK.defaultBlockState(),
                                2
                        );

                        if (changed) {
                            session.changedBlocks++;
                        }
                    }
                }
            }
        }
    }

    /** Детерминированный рисунок жил скалка: одинаковый при каждом запуске. */
    private static boolean isSculkVein(int x, int z) {
        long mixed = (x * 73_428_767L) ^ (z * 912_931L);

        return (mixed & 7L) < 3L;
    }

    private static Map<ResourceKey<Level>, SpreadSession> sessions(
            WaveType type
    ) {
        return type == WaveType.BEDROCK
                ? BEDROCK_SESSIONS
                : SCULK_SESSIONS;
    }

    public static void stopBedrock(ServerLevel level) {
        stop(level, WaveType.BEDROCK);
    }

    public static void stopSculk(ServerLevel level) {
        stop(level, WaveType.SCULK);
    }

    private static void stop(
            ServerLevel level,
            WaveType type
    ) {
        SpreadSession removed =
                sessions(type).remove(level.dimension());

        if (removed != null) {
            OneBlockPlus.LOGGER.info(
                    "Wide {} wave stopped. Changed blocks: {}.",
                    type.name().toLowerCase(),
                    removed.changedBlocks
            );
        }
    }
}