package net.foxmediax.oneblockplus.core;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Arrays;

/**
 * Сохраняет исходную высоту поверхности до уничтожения ландшафта.
 *
 * Область соответствует 64 x 64 чанкам вокруг кинематографической деревни.
 * Два массива кеша занимают около 8 MiB (2 x 1024 x 1024 int).
 */
public final class CinematicWorldSurfaceCache {

    private static final int MIN_CHUNK_X = -33;
    private static final int MAX_CHUNK_X = 30;
    private static final int MIN_CHUNK_Z = -31;
    private static final int MAX_CHUNK_Z = 32;

    private static final int MIN_X = MIN_CHUNK_X * 16;
    private static final int MAX_X = MAX_CHUNK_X * 16 + 15;
    private static final int MIN_Z = MIN_CHUNK_Z * 16;
    private static final int MAX_Z = MAX_CHUNK_Z * 16 + 15;

    private static final int WIDTH = MAX_X - MIN_X + 1;
    private static final int DEPTH = MAX_Z - MIN_Z + 1;
    private static final int UNCAPTURED = Integer.MIN_VALUE;

    private static ResourceKey<Level> dimension;
    private static int[] surfaceHeights;
    private static int[] highestBlockHeights;

    private CinematicWorldSurfaceCache() {
    }

    /** Начинает новый кеш для измерения кат-сцены. */
    public static void begin(ServerLevel level) {
        dimension = level.dimension();
        surfaceHeights = new int[WIDTH * DEPTH];
        highestBlockHeights = new int[WIDTH * DEPTH];

        Arrays.fill(surfaceHeights, UNCAPTURED);
        Arrays.fill(highestBlockHeights, UNCAPTURED);
    }

    /**
     * Сохраняет высоты заданной области. Метод разбивает её по чанкам,
     * чтобы до чтения высот гарантировать загрузку каждого чанка.
     */
    public static void captureRange(
            ServerLevel level,
            int minX,
            int maxX,
            int minZ,
            int maxZ
    ) {
        ensureCache(level);

        int boundedMinX = Math.max(MIN_X, minX);
        int boundedMaxX = Math.min(MAX_X, maxX);
        int boundedMinZ = Math.max(MIN_Z, minZ);
        int boundedMaxZ = Math.min(MAX_Z, maxZ);

        if (boundedMinX > boundedMaxX || boundedMinZ > boundedMaxZ) {
            return;
        }

        int firstChunkX = Math.floorDiv(boundedMinX, 16);
        int lastChunkX = Math.floorDiv(boundedMaxX, 16);
        int firstChunkZ = Math.floorDiv(boundedMinZ, 16);
        int lastChunkZ = Math.floorDiv(boundedMaxZ, 16);

        for (int chunkX = firstChunkX; chunkX <= lastChunkX; chunkX++) {
            for (int chunkZ = firstChunkZ; chunkZ <= lastChunkZ; chunkZ++) {
                level.getChunkAt(new BlockPos(
                        chunkX * 16 + 8,
                        Math.max(level.getMinY() + 1, level.getSeaLevel()),
                        chunkZ * 16 + 8
                ));

                int fromX = Math.max(boundedMinX, chunkX * 16);
                int toX = Math.min(boundedMaxX, chunkX * 16 + 15);
                int fromZ = Math.max(boundedMinZ, chunkZ * 16);
                int toZ = Math.min(boundedMaxZ, chunkZ * 16 + 15);

                for (int x = fromX; x <= toX; x++) {
                    for (int z = fromZ; z <= toZ; z++) {
                        captureColumn(level, x, z);
                    }
                }
            }
        }
    }

    /** Сохраняет все 256 столбцов чанка до очистки чанка. */
    public static void captureChunk(
            ServerLevel level,
            int chunkX,
            int chunkZ
    ) {
        ensureCache(level);

        int minX = chunkX * 16;
        int minZ = chunkZ * 16;

        for (int x = minX; x < minX + 16; x++) {
            for (int z = minZ; z < minZ + 16; z++) {
                captureColumn(level, x, z);
            }
        }
    }

    /** Возвращает исходную высоту поверхности либо безопасный fallback. */
    public static int getSurfaceY(
            ServerLevel level,
            int x,
            int z
    ) {
        if (surfaceHeights == null
                || dimension == null
                || !dimension.equals(level.dimension())
                || x < MIN_X || x > MAX_X
                || z < MIN_Z || z > MAX_Z) {
            return level.getSeaLevel();
        }

        int value = surfaceHeights[index(x, z)];

        return value == UNCAPTURED
                ? level.getSeaLevel()
                : value;
    }

    /** Возвращает максимальную высоту всех блоков, включая листву. */
    public static int getHighestBlockY(
            ServerLevel level,
            int x,
            int z
    ) {
        if (highestBlockHeights == null
                || dimension == null
                || !dimension.equals(level.dimension())
                || x < MIN_X || x > MAX_X
                || z < MIN_Z || z > MAX_Z) {
            return level.getSeaLevel();
        }

        int value = highestBlockHeights[index(x, z)];

        return value == UNCAPTURED
                ? level.getSeaLevel()
                : value;
    }

    /** Освобождает память после завершения кат-сцены. */
    public static void clear(ServerLevel level) {
        if (dimension != null && dimension.equals(level.dimension())) {
            surfaceHeights = null;
            highestBlockHeights = null;
            dimension = null;
        }
    }

    private static void ensureCache(ServerLevel level) {
        if (surfaceHeights == null
                || dimension == null
                || !dimension.equals(level.dimension())) {
            begin(level);
        }
    }

    private static void captureColumn(
            ServerLevel level,
            int x,
            int z
    ) {
        if (x < MIN_X || x > MAX_X || z < MIN_Z || z > MAX_Z) {
            return;
        }

        int position = index(x, z);

        surfaceHeights[position] = level.getHeight(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                x,
                z
        );

        highestBlockHeights[position] = level.getHeight(
                Heightmap.Types.WORLD_SURFACE,
                x,
                z
        );
    }

    private static int index(int x, int z) {
        return (x - MIN_X) * DEPTH + (z - MIN_Z);
    }
}