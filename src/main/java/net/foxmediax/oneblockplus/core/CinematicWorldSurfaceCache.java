package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.HashMap;
import java.util.Map;

public final class CinematicWorldSurfaceCache {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int CACHE_RADIUS = 3000;

    private static final long CACHE_RADIUS_SQUARED =
            (long) CACHE_RADIUS * CACHE_RADIUS;

    private static ResourceKey<Level> dimension;

    private static final Map<Long, ChunkHeightData> CHUNKS =
            new HashMap<>();

    private static boolean registered;

    private static final class ChunkHeightData {

        private final int[] surface = new int[256];
        private final int[] highest = new int[256];
        private final int[] ground = new int[256];

        private final boolean[] captured = new boolean[256];
    }

    private CinematicWorldSurfaceCache() {
    }

    /*
     * ==============================================
     * НАЧАЛО КЕШИРОВАНИЯ
     * ==============================================
     */

    public static void begin(ServerLevel level) {

        dimension = level.dimension();

        CHUNKS.clear();

        registerChunkCapture();
    }

    private static void registerChunkCapture() {

        if (registered) {
            return;
        }

        ServerChunkEvents.CHUNK_LOAD.register(
                CinematicWorldSurfaceCache::onChunkLoad
        );

        registered = true;
    }

    private static void onChunkLoad(
            ServerLevel level,
            LevelChunk chunk,
            boolean generated
    ) {

        if (!isValidDimension(level)) {
            return;
        }

        ChunkPos position = chunk.getPos();

        captureChunk(
                level,
                position.x(),
                position.z()
        );
    }

    /*
     * ==============================================
     * СОХРАНЕНИЕ ЧАНКОВ
     * ==============================================
     */

    public static void captureRange(
            ServerLevel level,
            int minX,
            int maxX,
            int minZ,
            int maxZ
    ) {

        ensureCache(level);

        int minChunkX =
                Math.floorDiv(minX, 16);

        int maxChunkX =
                Math.floorDiv(maxX, 16);

        int minChunkZ =
                Math.floorDiv(minZ, 16);

        int maxChunkZ =
                Math.floorDiv(maxZ, 16);

        for (int chunkX = minChunkX;
             chunkX <= maxChunkX;
             chunkX++) {

            for (int chunkZ = minChunkZ;
                 chunkZ <= maxChunkZ;
                 chunkZ++) {

                if (!chunkIntersectsRadius(chunkX, chunkZ)) {
                    continue;
                }

                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }

                captureChunk(
                        level,
                        chunkX,
                        chunkZ
                );
            }
        }
    }

    public static void captureChunk(
            ServerLevel level,
            int chunkX,
            int chunkZ
    ) {

        ensureCache(level);

        if (!level.hasChunk(chunkX, chunkZ)
                || !chunkIntersectsRadius(chunkX, chunkZ)) {
            return;
        }

        ChunkHeightData data =
                CHUNKS.computeIfAbsent(
                        chunkKey(chunkX, chunkZ),
                        ignored -> new ChunkHeightData()
                );

        int minX = chunkX * 16;
        int minZ = chunkZ * 16;

        for (int x = minX; x < minX + 16; x++) {

            for (int z = minZ; z < minZ + 16; z++) {

                if (!isInsideRadius(x, z)) {
                    continue;
                }

                captureColumn(
                        level,
                        data,
                        x,
                        z
                );
            }
        }
    }

    private static void captureColumn(
            ServerLevel level,
            ChunkHeightData data,
            int x,
            int z
    ) {

        int index =
                ((x & 15) << 4) | (z & 15);

        if (data.captured[index]) {
            return;
        }

        data.surface[index] =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        x,
                        z
                );

        data.highest[index] =
                level.getHeight(
                        Heightmap.Types.WORLD_SURFACE,
                        x,
                        z
                );

        data.ground[index] =
                level.getHeight(
                        Heightmap.Types.OCEAN_FLOOR,
                        x,
                        z
                );

        data.captured[index] = true;
    }

    /*
     * ==============================================
     * ПОЛУЧЕНИЕ ИСХОДНЫХ ВЫСОТ
     * ==============================================
     */

    public static int getSurfaceY(
            ServerLevel level,
            int x,
            int z
    ) {

        return getHeight(
                level,
                x,
                z,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                0
        );
    }

    public static int getHighestBlockY(
            ServerLevel level,
            int x,
            int z
    ) {

        return getHeight(
                level,
                x,
                z,
                Heightmap.Types.WORLD_SURFACE,
                1
        );
    }

    public static int getGroundSurfaceY(
            ServerLevel level,
            int x,
            int z
    ) {

        return getHeight(
                level,
                x,
                z,
                Heightmap.Types.OCEAN_FLOOR,
                2
        );
    }

    private static int getHeight(
            ServerLevel level,
            int x,
            int z,
            Heightmap.Types type,
            int dataType
    ) {

        if (!isValidDimension(level)
                || !isInsideRadius(x, z)) {

            return level.getHeight(type, x, z);
        }

        ChunkHeightData data =
                CHUNKS.get(
                        chunkKey(
                                Math.floorDiv(x, 16),
                                Math.floorDiv(z, 16)
                        )
                );

        if (data == null) {
            return level.getHeight(type, x, z);
        }

        int index =
                ((x & 15) << 4) | (z & 15);

        if (!data.captured[index]) {
            return level.getHeight(type, x, z);
        }

        return switch (dataType) {
            case 0 -> data.surface[index];
            case 1 -> data.highest[index];
            case 2 -> data.ground[index];
            default -> level.getHeight(type, x, z);
        };
    }

    /*
     * ==============================================
     * ПРОВЕРКИ ГРАНИЦ
     * ==============================================
     */

    private static boolean isInsideRadius(
            int x,
            int z
    ) {

        long dx = x - CENTER_X;
        long dz = z - CENTER_Z;

        return dx * dx + dz * dz
                <= CACHE_RADIUS_SQUARED;
    }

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
                <= CACHE_RADIUS_SQUARED;
    }

    private static long chunkKey(
            int chunkX,
            int chunkZ
    ) {

        return ((long) chunkX << 32)
                ^ (chunkZ & 0xFFFFFFFFL);
    }

    private static boolean isValidDimension(
            ServerLevel level
    ) {

        return dimension != null
                && dimension.equals(level.dimension());
    }

    private static void ensureCache(
            ServerLevel level
    ) {

        if (!isValidDimension(level)) {
            begin(level);
        }
    }

    /*
     * ==============================================
     * ОЧИСТКА
     * ==============================================
     */

    public static void clear(ServerLevel level) {

        if (!isValidDimension(level)) {
            return;
        }

        CHUNKS.clear();

        dimension = null;
    }
}