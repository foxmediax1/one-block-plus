package net.foxmediax.oneblockplus.core;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Arrays;

/**
 * Сохраняет исходные высоты поверхности до уничтожения мира.
 *
 * Область: 64 x 64 чанка.
 *
 * Кеш используется внешним и центральным разрушением,
 * а также последующими волнами бедрока и скалка.
 */
public final class CinematicWorldSurfaceCache {

    private static final int MIN_CHUNK_X = -33;
    private static final int MAX_CHUNK_X = 30;

    private static final int MIN_CHUNK_Z = -31;
    private static final int MAX_CHUNK_Z = 32;

    private static final int MIN_X =
            MIN_CHUNK_X * 16;

    private static final int MAX_X =
            MAX_CHUNK_X * 16 + 15;

    private static final int MIN_Z =
            MIN_CHUNK_Z * 16;

    private static final int MAX_Z =
            MAX_CHUNK_Z * 16 + 15;

    private static final int WIDTH =
            MAX_X - MIN_X + 1;

    private static final int DEPTH =
            MAX_Z - MIN_Z + 1;

    private static final int UNCAPTURED =
            Integer.MIN_VALUE;

    private static ResourceKey<Level> dimension;

    private static int[] surfaceHeights;

    private static int[] highestBlockHeights;

    /*
     * Высота твёрдого дна без учёта воды.
     * Нужна, чтобы заражение не заменяло океан.
     */
    private static int[] groundSurfaceHeights;

    private CinematicWorldSurfaceCache() {
    }

    /**
     * Начинает новый кеш для измерения кат-сцены.
     */
    public static void begin(ServerLevel level) {

        dimension =
                level.dimension();

        int cacheSize =
                WIDTH * DEPTH;

        surfaceHeights =
                new int[cacheSize];

        highestBlockHeights =
                new int[cacheSize];

        groundSurfaceHeights =
                new int[cacheSize];

        Arrays.fill(
                surfaceHeights,
                UNCAPTURED
        );

        Arrays.fill(
                highestBlockHeights,
                UNCAPTURED
        );

        Arrays.fill(
                groundSurfaceHeights,
                UNCAPTURED
        );
    }

    /**
     * Сохраняет высоты загруженных чанков заданной области.
     *
     * Незагруженные чанки пропускаются:
     * кеш не должен запускать их генерацию.
     */
    public static void captureRange(
            ServerLevel level,
            int minX,
            int maxX,
            int minZ,
            int maxZ
    ) {

        ensureCache(level);

        int boundedMinX =
                Math.max(MIN_X, minX);

        int boundedMaxX =
                Math.min(MAX_X, maxX);

        int boundedMinZ =
                Math.max(MIN_Z, minZ);

        int boundedMaxZ =
                Math.min(MAX_Z, maxZ);

        if (boundedMinX > boundedMaxX
                || boundedMinZ > boundedMaxZ) {
            return;
        }

        int firstChunkX =
                Math.floorDiv(boundedMinX, 16);

        int lastChunkX =
                Math.floorDiv(boundedMaxX, 16);

        int firstChunkZ =
                Math.floorDiv(boundedMinZ, 16);

        int lastChunkZ =
                Math.floorDiv(boundedMaxZ, 16);

        for (int chunkX = firstChunkX;
             chunkX <= lastChunkX;
             chunkX++) {

            for (int chunkZ = firstChunkZ;
                 chunkZ <= lastChunkZ;
                 chunkZ++) {

                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }

                int fromX =
                        Math.max(
                                boundedMinX,
                                chunkX * 16
                        );

                int toX =
                        Math.min(
                                boundedMaxX,
                                chunkX * 16 + 15
                        );

                int fromZ =
                        Math.max(
                                boundedMinZ,
                                chunkZ * 16
                        );

                int toZ =
                        Math.min(
                                boundedMaxZ,
                                chunkZ * 16 + 15
                        );

                for (int x = fromX; x <= toX; x++) {

                    for (int z = fromZ; z <= toZ; z++) {
                        captureColumn(level, x, z);
                    }
                }
            }
        }
    }

    /**
     * Сохраняет все 256 столбцов уже загруженного чанка.
     *
     * Если высоты были сохранены ранее, они не перезаписываются.
     */
    public static void captureChunk(
            ServerLevel level,
            int chunkX,
            int chunkZ
    ) {

        ensureCache(level);

        if (!level.hasChunk(chunkX, chunkZ)) {
            return;
        }

        int minX =
                chunkX * 16;

        int minZ =
                chunkZ * 16;

        for (int x = minX; x < minX + 16; x++) {

            for (int z = minZ; z < minZ + 16; z++) {
                captureColumn(level, x, z);
            }
        }
    }

    /**
     * Возвращает исходную высоту поверхности.
     *
     * При отсутствии сохранённых данных используется
     * безопасная высота уровня моря.
     */
    public static int getSurfaceY(
            ServerLevel level,
            int x,
            int z
    ) {

        if (!isValidCache(level, x, z)) {
            return level.getSeaLevel();
        }

        int value =
                surfaceHeights[index(x, z)];

        return value == UNCAPTURED
                ? level.getSeaLevel()
                : value;
    }

    /**
     * Возвращает высоту твёрдого дна без учёта жидкости.
     *
     * Значение Heightmap.OCEAN_FLOOR является высотой
     * первого свободного блока над твёрдым основанием.
     */
    public static int getGroundSurfaceY(
            ServerLevel level,
            int x,
            int z
    ) {

        if (!isValidCache(level, x, z)) {
            return level.getSeaLevel();
        }

        int value =
                groundSurfaceHeights[index(x, z)];

        return value == UNCAPTURED
                ? level.getSeaLevel()
                : value;
    }

    /**
     * Возвращает максимальную исходную высоту блоков,
     * включая листву и крыши построек.
     */
    public static int getHighestBlockY(
            ServerLevel level,
            int x,
            int z
    ) {

        if (!isValidCache(level, x, z)) {
            return level.getSeaLevel();
        }

        int value =
                highestBlockHeights[index(x, z)];

        return value == UNCAPTURED
                ? level.getSeaLevel()
                : value;
    }

    /**
     * Освобождает память после завершения кат-сцены.
     */
    public static void clear(ServerLevel level) {

        if (dimension == null
                || !dimension.equals(level.dimension())) {
            return;
        }

        surfaceHeights = null;
        highestBlockHeights = null;
        groundSurfaceHeights = null;

        dimension = null;
    }

    /**
     * Проверяет соответствие кеша измерению и координатам.
     */
    private static boolean isValidCache(
            ServerLevel level,
            int x,
            int z
    ) {

        return surfaceHeights != null
                && highestBlockHeights != null
                && groundSurfaceHeights != null
                && dimension != null
                && dimension.equals(level.dimension())
                && x >= MIN_X
                && x <= MAX_X
                && z >= MIN_Z
                && z <= MAX_Z;
    }

    /**
     * Создаёт кеш, если он ещё не существует
     * или относится к другому измерению.
     */
    private static void ensureCache(ServerLevel level) {

        if (surfaceHeights == null
                || highestBlockHeights == null
                || groundSurfaceHeights == null
                || dimension == null
                || !dimension.equals(level.dimension())) {

            begin(level);
        }
    }

    /**
     * Сохраняет высоты одного столбца только при первом обращении.
     */
    private static void captureColumn(
            ServerLevel level,
            int x,
            int z
    ) {

        if (x < MIN_X
                || x > MAX_X
                || z < MIN_Z
                || z > MAX_Z) {
            return;
        }

        int position =
                index(x, z);

        /*
         * Не перезаписываем исходные высоты после того,
         * как чанк уже был частично или полностью очищен.
         */
        if (surfaceHeights[position] != UNCAPTURED
                && highestBlockHeights[position] != UNCAPTURED
                && groundSurfaceHeights[position] != UNCAPTURED) {
            return;
        }

        surfaceHeights[position] =
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        x,
                        z
                );

        highestBlockHeights[position] =
                level.getHeight(
                        Heightmap.Types.WORLD_SURFACE,
                        x,
                        z
                );

        groundSurfaceHeights[position] =
                level.getHeight(
                        Heightmap.Types.OCEAN_FLOOR,
                        x,
                        z
                );
    }

    private static int index(
            int x,
            int z
    ) {
        return (x - MIN_X) * DEPTH
                + (z - MIN_Z);
    }
}