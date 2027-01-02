package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import net.minecraft.world.phys.AABB;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

/**
 * Постепенно покрывает загруженную часть области 64 x 64 чанка
 * бедроком и скалком.
 *
 * Незагруженные чанки не генерируются во время кат-сцены.
 */
public final class CinematicWideWorldCorruptionManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int MIN_CHUNK_X = -33;
    private static final int MAX_CHUNK_X = 30;

    private static final int MIN_CHUNK_Z = -31;
    private static final int MAX_CHUNK_Z = 32;

    /*
     * Один серверный тик обрабатывает не более двух загруженных
     * чанков, чтобы не создавать слишком большие скачки нагрузки.
     */
    private static final int LOADED_CHUNKS_PER_TICK = 2;

    /*
     * Незагруженные чанки пропускаются без генерации.
     */
    private static final int CHUNK_SCAN_BUDGET_PER_TICK = 256;

    private static final Map<
            ResourceKey<Level>,
            SpreadSession
            > BEDROCK_SESSIONS = new HashMap<>();

    private static final Map<
            ResourceKey<Level>,
            SpreadSession
            > SCULK_SESSIONS = new HashMap<>();

    private static boolean registered;

    private static final List<ChunkCoordinate> ORDERED_CHUNKS =
            createChunkOrder();

    private CinematicWideWorldCorruptionManager() {
    }

    private enum WaveType {
        BEDROCK,
        SCULK
    }

    private record ChunkCoordinate(
            int x,
            int z
    ) {
    }

    private static final class SpreadSession {

        private final ServerLevel level;

        private final WaveType type;

        private int chunkIndex;

        private int processedChunks;

        private int skippedChunks;

        private long changedBlocks;

        private SpreadSession(
                ServerLevel level,
                WaveType type
        ) {

            this.level = level;

            this.type = type;
        }
    }

    /**
     * Формирует радиальный порядок обработки чанков.
     */
    private static List<ChunkCoordinate> createChunkOrder() {

        List<ChunkCoordinate> chunks =
                new ArrayList<>(64 * 64);

        for (int x = MIN_CHUNK_X;
             x <= MAX_CHUNK_X;
             x++) {

            for (int z = MIN_CHUNK_Z;
                 z <= MAX_CHUNK_Z;
                 z++) {

                chunks.add(
                        new ChunkCoordinate(x, z)
                );
            }
        }

        int centerChunkX =
                Math.floorDiv(CENTER_X, 16);

        int centerChunkZ =
                Math.floorDiv(CENTER_Z, 16);

        chunks.sort(
                Comparator.comparingLong(chunk -> {

                    long dx =
                            chunk.x() - centerChunkX;

                    long dz =
                            chunk.z() - centerChunkZ;

                    return dx * dx + dz * dz;
                })
        );

        return List.copyOf(chunks);
    }

    /**
     * Регистрирует серверный обработчик один раз.
     */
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
                new SpreadSession(
                        level,
                        type
                )
        );

        OneBlockPlus.LOGGER.info(
                "Wide {} wave started. Total chunk coordinates: {}.",
                type.name().toLowerCase(),
                ORDERED_CHUNKS.size()
        );
    }

    /**
     * Главный серверный цикл.
     */
    private static void tick(MinecraftServer server) {

        processSessions(BEDROCK_SESSIONS);

        processSessions(SCULK_SESSIONS);
    }

    /**
     * Обрабатывает одну волну с ограничением нагрузки.
     */
    private static void processSessions(
            Map<ResourceKey<Level>, SpreadSession> sessions
    ) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                SpreadSession
                >> iterator =
                sessions.entrySet().iterator();

        while (iterator.hasNext()) {

            SpreadSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                iterator.remove();

                continue;
            }

            int processedThisTick = 0;

            int scannedThisTick = 0;

            while (session.chunkIndex < ORDERED_CHUNKS.size()
                    && processedThisTick < LOADED_CHUNKS_PER_TICK
                    && scannedThisTick < CHUNK_SCAN_BUDGET_PER_TICK) {

                ChunkCoordinate chunk =
                        ORDERED_CHUNKS.get(
                                session.chunkIndex++
                        );

                scannedThisTick++;

                /*
                 * Не загружаем и не генерируем чанк.
                 */
                if (!session.level.hasChunk(
                        chunk.x(),
                        chunk.z()
                )) {

                    session.skippedChunks++;

                    continue;
                }

                /*
                 * Сохраняем исходную поверхность до её изменения.
                 * Повторное сохранение не перезаписывает старые значения.
                 */
                CinematicWorldSurfaceCache.captureChunk(
                        session.level,
                        chunk.x(),
                        chunk.z()
                );

                spreadChunk(
                        session,
                        chunk
                );

                session.processedChunks++;

                processedThisTick++;
            }

            if (session.chunkIndex >= ORDERED_CHUNKS.size()) {

                OneBlockPlus.LOGGER.info(
                        "Wide {} wave completed. Processed chunks: {}, skipped chunks: {}, changed blocks: {}.",
                        session.type.name().toLowerCase(),
                        session.processedChunks,
                        session.skippedChunks,
                        session.changedBlocks
                );

                iterator.remove();
            }
        }
    }

    /**
     * Наносит бедрок на все блоки от исходной поверхности
     * до верхней части каждой постройки или дерева.
     *
     * Используется исходный кеш высот, поэтому результат
     * не зависит от того, успела ли измениться Heightmap.
     */
    private static void spreadChunk(
            SpreadSession session,
            ChunkCoordinate chunk
    ) {

        ServerLevel level =
                session.level;

        int minX =
                chunk.x() * 16;

        int minZ =
                chunk.z() * 16;

        if (session.type == WaveType.BEDROCK) {

            spreadBedrockSurface(
                    session,
                    minX,
                    minZ
            );

            removeLivingEntities(
                    level,
                    minX,
                    minZ
            );

            return;
        }

        spreadSculkSurface(
                session,
                minX,
                minZ
        );
    }

    /**
     * Полное вертикальное покрытие бедроком.
     */
    private static void spreadBedrockSurface(
            SpreadSession session,
            int minX,
            int minZ
    ) {

        ServerLevel level =
                session.level;

        int minY =
                level.getMinY();

        int maxWorldY =
                level.getMaxY() - 1;

        BlockPos.MutableBlockPos position =
                new BlockPos.MutableBlockPos();

        var bedrock =
                Blocks.BEDROCK.defaultBlockState();

        boolean beaconActive =
                CinematicSurfaceBeaconManager.isActive(level);

        for (int x = minX; x < minX + 16; x++) {

            for (int z = minZ; z < minZ + 16; z++) {

                /*
                 * Не заливаем бедроком площадку маяка,
                 * иначе волна уничтожит только что созданную структуру.
                 */
                if (beaconActive
                        && Math.abs(x + 18) <= 8
                        && Math.abs(z) <= 8) {
                    continue;
                }

                int groundHeight =
                        CinematicWorldSurfaceCache.getGroundSurfaceY(
                                level,
                                x,
                                z
                        );

                int highestHeight =
                        CinematicWorldSurfaceCache.getHighestBlockY(
                                level,
                                x,
                                z
                        );

                /*
                 * getGroundSurfaceY / getHighestBlockY возвращают
                 * Y самого верхнего блока (heightmap уже вычел 1),
                 * поэтому колонка должна включать и этот слой.
                 */
                int bottomY =
                        Math.max(
                                minY,
                                groundHeight
                        );

                int topY =
                        Math.min(
                                maxWorldY,
                                highestHeight
                        );

                if (topY < bottomY) {
                    continue;
                }

                /*
                 * Не просто ставим два слоя на поверхности,
                 * а заменяем всю вертикальную колонку.
                 */
                for (int y = bottomY; y <= topY; y++) {

                    position.set(
                            x,
                            y,
                            z
                    );

                    if (level.getBlockState(position)
                            .is(Blocks.BEDROCK)) {

                        continue;
                    }

                    if (level.setBlock(
                            position,
                            bedrock,
                            2
                    )) {

                        session.changedBlocks++;
                    }
                }
            }
        }
    }

    /**
     * Оставшиеся жители, животные и монстры удаляются
     * из обработанного бедроком чанка.
     */
    private static void removeLivingEntities(
            ServerLevel level,
            int minX,
            int minZ
    ) {

        AABB chunkBounds =
                new AABB(
                        minX,
                        level.getMinY(),
                        minZ,
                        minX + 16.0D,
                        level.getMaxY(),
                        minZ + 16.0D
                );

        List<LivingEntity> entities =
                level.getEntitiesOfClass(
                        LivingEntity.class,
                        chunkBounds,
                        entity ->
                                !(entity instanceof Player)
                                        && !entity.isRemoved()
                );

        for (LivingEntity entity : entities) {

            entity.kill(level);

            if (entity.isAlive()) {
                entity.discard();
            }
        }
    }

    /**
     * Волна скалка сохраняет прежнюю логику.
     */
    private static void spreadSculkSurface(
            SpreadSession session,
            int minX,
            int minZ
    ) {

        ServerLevel level =
                session.level;

        for (int x = minX; x < minX + 16; x++) {

            for (int z = minZ; z < minZ + 16; z++) {

                if (!isSculkVein(x, z)) {
                    continue;
                }

                int groundSurfaceY =
                        CinematicWorldSurfaceCache.getGroundSurfaceY(
                                level,
                                x,
                                z
                        );

                int topY =
                        groundSurfaceY;

                if (topY <= level.getMinY()
                        || topY >= level.getMaxY()) {

                    continue;
                }

                boolean changed =
                        level.setBlock(
                                new BlockPos(
                                        x,
                                        topY,
                                        z
                                ),
                                Blocks.SCULK.defaultBlockState(),
                                2
                        );

                if (changed) {
                    session.changedBlocks++;
                }
            }
        }
    }

    /**
     * Детерминированный рисунок жил скалка.
     * При каждом запуске рисунок одинаковый.
     */
    private static boolean isSculkVein(
            int x,
            int z
    ) {

        long mixed =
                (x * 73_428_767L)
                        ^ (z * 912_931L);

        return (mixed & 7L) < 3L;
    }

    private static Map<ResourceKey<Level>, SpreadSession> sessions(
            WaveType type
    ) {

        return type == WaveType.BEDROCK
                ? BEDROCK_SESSIONS
                : SCULK_SESSIONS;
    }

    public static boolean isBedrockRunning(ServerLevel level) {

        return BEDROCK_SESSIONS.containsKey(
                level.dimension()
        );
    }

    public static boolean isSculkRunning(ServerLevel level) {

        return SCULK_SESSIONS.containsKey(
                level.dimension()
        );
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
                    "Wide {} wave stopped. Processed chunks: {}, changed blocks: {}.",
                    type.name().toLowerCase(),
                    removed.processedChunks,
                    removed.changedBlocks
            );
        }
    }
}