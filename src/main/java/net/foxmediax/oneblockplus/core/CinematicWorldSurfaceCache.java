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

    /*
     * ВАЖНО:
     *
     * Здесь нельзя вызывать level.getHeight().
     * Событие вызывается во время загрузки чанка.
     * Запрос высоты через Level может запустить
     * синхронную загрузку другого чанка и заблокировать сервер.
     *
     * Используем непосредственно переданный LevelChunk.
     */

    private static void onChunkLoad(
            ServerLevel level,
            LevelChunk chunk,
            boolean generated
    ) {

        if (!isValidDimension(level)) {
            return;
        }

        captureLoadedChunk(level, chunk);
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

    /**
     * Сохраняет высоты уже загруженного чанка.
     *
     * getChunkNow() возвращает чанк, если он уже загружен,
     * и не запускает его синхронную генерацию.
     */
    public static void captureChunk(
            ServerLevel level,
            int chunkX,
            int chunkZ
    ) {

        ensureCache(level);

        if (!chunkIntersectsRadius(chunkX, chunkZ)) {
            return;
        }

        LevelChunk chunk =
                level.getChunkSource().getChunkNow(
                        chunkX,
                        chunkZ
                );

        if (chunk == null) {
            return;
        }

        captureLoadedChunk(
                level,
                chunk
        );
    }

    /**
     * Обрабатывает непосредственно уже загруженный объект чанка.
     */
    private static void captureLoadedChunk(
            ServerLevel level,
            LevelChunk chunk
    ) {

        ensureCache(level);

        ChunkPos position =
                chunk.getPos();

        int chunkX =
                position.x();

        int chunkZ =
                position.z();

        if (!chunkIntersectsRadius(chunkX, chunkZ)) {
            return;
        }

        ChunkHeightData data =
                CHUNKS.computeIfAbsent(
                        chunkKey(chunkX, chunkZ),
                        ignored -> new ChunkHeightData()
                );

        int minX =
                chunkX * 16;

        int minZ =
                chunkZ * 16;

        for (int localX = 0; localX < 16; localX++) {

            for (int localZ = 0; localZ < 16; localZ++) {

                int worldX =
                        minX + localX;

                int worldZ =
                        minZ + localZ;

                if (!isInsideRadius(worldX, worldZ)) {
                    continue;
                }

                captureColumn(
                        chunk,
                        data,
                        localX,
                        localZ
                );
            }
        }
    }

    /**
     * Сохраняет три высоты непосредственно из LevelChunk.
     *
     * Здесь нет запросов к ServerLevel и нет загрузки соседних чанков.
     */
    private static void captureColumn(
            LevelChunk chunk,
            ChunkHeightData data,
            int localX,
            int localZ
    ) {

        int index =
                (localX << 4) | localZ;

        if (data.captured[index]) {
            return;
        }

        data.surface[index] =
                chunk.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        localX,
                        localZ
                );

        data.highest[index] =
                chunk.getHeight(
                        Heightmap.Types.WORLD_SURFACE,
                        localX,
                        localZ
                );

        data.ground[index] =
                chunk.getHeight(
                        Heightmap.Types.OCEAN_FLOOR,
                        localX,
                        localZ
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

    /**
     * Получает высоту без принудительной загрузки чанка
     * внутри кинематографического измерения.
     */
    private static int getHeight(
            ServerLevel level,
            int x,
            int z,
            Heightmap.Types type,
            int dataType
    ) {

        if (!isValidDimension(level)
                || !isInsideRadius(x, z)) {

            return level.getHeight(
                    type,
                    x,
                    z
            );
        }

        int chunkX =
                Math.floorDiv(x, 16);

        int chunkZ =
                Math.floorDiv(z, 16);

        int index =
                ((x & 15) << 4) | (z & 15);

        ChunkHeightData data =
                CHUNKS.get(
                        chunkKey(chunkX, chunkZ)
                );

        if (data != null && data.captured[index]) {

            return switch (dataType) {
                case 0 -> data.surface[index];
                case 1 -> data.highest[index];
                case 2 -> data.ground[index];
                default -> data.surface[index];
            };
        }

        /*
         * Если высота ещё не попала в кеш,
         * пробуем прочитать её из уже загруженного чанка.
         *
         * Никакой синхронной генерации здесь не происходит.
         */

        LevelChunk loadedChunk =
                level.getChunkSource().getChunkNow(
                        chunkX,
                        chunkZ
                );

        if (loadedChunk != null) {

            return loadedChunk.getHeight(
                    type,
                    x & 15,
                    z & 15
            );
        }

        /*
         * Чанк ещё не загружен.
         * Не блокируем сервер ожиданием его генерации.
         */

        return level.getMinY();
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

        long dx =
                x - CENTER_X;

        long dz =
                z - CENTER_Z;

        return dx * dx + dz * dz
                <= CACHE_RADIUS_SQUARED;
    }

    private static boolean chunkIntersectsRadius(
            int chunkX,
            int chunkZ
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