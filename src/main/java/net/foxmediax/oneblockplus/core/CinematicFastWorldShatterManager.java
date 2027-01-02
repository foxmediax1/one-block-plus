package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

public final class CinematicFastWorldShatterManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    /*
     * Уничтожение ограничено 3000 блоками во всех направлениях
     * от центра (по X и Z; по Y — вся высота мира).
     */
    private static final int DESTRUCTION_RADIUS = 3000;

    private static final long DESTRUCTION_RADIUS_SQUARED =
            (long) DESTRUCTION_RADIUS * DESTRUCTION_RADIUS;

    private static final int MIN_CHUNK_X =
            Math.floorDiv(
                    CENTER_X - DESTRUCTION_RADIUS,
                    16
            );

    private static final int MAX_CHUNK_X =
            Math.floorDiv(
                    CENTER_X + DESTRUCTION_RADIUS,
                    16
            );

    private static final int MIN_CHUNK_Z =
            Math.floorDiv(
                    CENTER_Z - DESTRUCTION_RADIUS,
                    16
            );

    private static final int MAX_CHUNK_Z =
            Math.floorDiv(
                    CENTER_Z + DESTRUCTION_RADIUS,
                    16
            );

    private static final int SCAN_CHUNKS_PER_TICK = 8192;

    private static final int MAX_BLOCKS_PER_TICK = 60_000;

    private static final long MAX_NANOS_PER_TICK =
            8_000_000L;

    private static final int BEACON_KEEP_RADIUS = 8;

    private static final List<ChunkCoordinate> ORDERED_CHUNKS =
            createChunkOrder();

    private static final Map<
            ResourceKey<Level>,
            ShatterSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicFastWorldShatterManager() {
    }

    private record ChunkCoordinate(
            int x,
            int z
    ) {
    }

    private static final class ColumnTask {

        private final int x;
        private final int z;

        private final int maxY;

        private int nextY;

        private final long distanceSquared;

        private ColumnTask(
                int x,
                int z,
                int minY,
                int maxY
        ) {

            this.x = x;
            this.z = z;

            this.nextY = minY;
            this.maxY = maxY;

            long dx = x - CENTER_X;
            long dz = z - CENTER_Z;

            this.distanceSquared =
                    dx * dx + dz * dz;
        }

        private boolean isComplete() {
            return nextY > maxY;
        }
    }

    private static final class ShatterSession {

        private final ServerLevel level;

        private final PriorityQueue<ColumnTask> columns =
                new PriorityQueue<>(
                        Comparator.comparingLong(
                                task -> task.distanceSquared
                        )
                );

        private final Set<Long> scannedChunks =
                new HashSet<>();

        private int scanIndex;

        private boolean scanComplete;

        private long changedBlocks;

        private ShatterSession(ServerLevel level) {
            this.level = level;
        }

        private boolean isComplete() {

            return scanComplete
                    && columns.isEmpty();
        }
    }

    /*
     * ==============================================
     * СОЗДАНИЕ РАДИАЛЬНОГО ПОРЯДКА ЧАНКОВ
     * ==============================================
     */

    private static List<ChunkCoordinate> createChunkOrder() {

        List<ChunkCoordinate> chunks =
                new ArrayList<>();

        for (int chunkX = MIN_CHUNK_X;
             chunkX <= MAX_CHUNK_X;
             chunkX++) {

            for (int chunkZ = MIN_CHUNK_Z;
                 chunkZ <= MAX_CHUNK_Z;
                 chunkZ++) {

                chunks.add(
                        new ChunkCoordinate(
                                chunkX,
                                chunkZ
                        )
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
                CinematicFastWorldShatterManager::tick
        );

        ServerChunkEvents.CHUNK_LOAD.register(
                CinematicFastWorldShatterManager::onChunkLoad
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic 1000-block world shatter manager registered."
        );
    }

    /*
     * ==============================================
     * ОБРАБОТКА НОВЫХ ЧАНКОВ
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

        ShatterSession session =
                SESSIONS.get(level.dimension());

        if (session == null) {
            return;
        }

        var position =
                chunk.getPos();

        int chunkX =
                position.x();

        int chunkZ =
                position.z();

        if (!chunkIntersectsRadius(chunkX, chunkZ)) {
            return;
        }

        long key =
                chunkKey(chunkX, chunkZ);

        if (!session.scannedChunks.add(key)) {
            return;
        }

        addChunkColumns(
                session,
                new ChunkCoordinate(
                        chunkX,
                        chunkZ
                )
        );
    }

    /*
     * ==============================================
     * ЗАПУСК
     * ==============================================
     */

    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "World shattering cancelled: wrong dimension."
            );

            return;
        }

        register();

        if (SESSIONS.containsKey(level.dimension())) {
            return;
        }

        SESSIONS.put(
                level.dimension(),
                new ShatterSession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic world destruction started. Radius: {} blocks. Chunk coordinates: {}.",
                DESTRUCTION_RADIUS,
                ORDERED_CHUNKS.size()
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
                ShatterSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            ShatterSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                iterator.remove();

                continue;
            }

            scanLoadedChunks(session);

            if (session.scanComplete) {
                processColumns(session);
            }

            if (!session.isComplete()) {
                continue;
            }

            finish(session.level);

            OneBlockPlus.LOGGER.info(
                    "Cinematic world destruction completed. Removed blocks: {}.",
                    session.changedBlocks
            );

            iterator.remove();
        }
    }

    /*
     * ==============================================
     * СКАНИРОВАНИЕ ЧАНКОВ
     * ==============================================
     */

    private static void scanLoadedChunks(
            ShatterSession session
    ) {

        int scanned = 0;

        while (session.scanIndex < ORDERED_CHUNKS.size()
                && scanned < SCAN_CHUNKS_PER_TICK) {

            ChunkCoordinate chunk =
                    ORDERED_CHUNKS.get(
                            session.scanIndex++
                    );

            scanned++;

            if (!chunkIntersectsRadius(
                    chunk.x(),
                    chunk.z()
            )) {
                continue;
            }

            if (!session.level.hasChunk(
                    chunk.x(),
                    chunk.z()
            )) {
                continue;
            }

            long key =
                    chunkKey(
                            chunk.x(),
                            chunk.z()
                    );

            if (!session.scannedChunks.add(key)) {
                continue;
            }

            addChunkColumns(
                    session,
                    chunk
            );
        }

        if (session.scanIndex >= ORDERED_CHUNKS.size()) {

            session.scanComplete = true;

            OneBlockPlus.LOGGER.info(
                    "Cinematic destruction scan completed. Columns queued: {}.",
                    session.columns.size()
            );
        }
    }

    /*
     * ==============================================
     * ДОБАВЛЕНИЕ СТОЛБЦОВ ЧАНКА В ОЧЕРЕДЬ
     * ==============================================
     */

    private static void addChunkColumns(
            ShatterSession session,
            ChunkCoordinate chunk
    ) {

        ServerLevel level =
                session.level;

        if (!level.hasChunk(chunk.x(), chunk.z())) {
            return;
        }

        CinematicWorldSurfaceCache.captureChunk(
                level,
                chunk.x(),
                chunk.z()
        );

        int minX =
                chunk.x() * 16;

        int minZ =
                chunk.z() * 16;

        int minY =
                level.getMinY();

        int maxWorldY =
                level.getMaxY() - 1;

        int beaconPlatformY =
                CinematicSurfaceBeaconManager.getPlatformY(level);

        boolean protectBeacon =
                beaconPlatformY > minY + 8;

        for (int x = minX; x < minX + 16; x++) {

            for (int z = minZ; z < minZ + 16; z++) {

                long dx =
                        x - CENTER_X;

                long dz =
                        z - CENTER_Z;

                if (dx * dx + dz * dz
                        > DESTRUCTION_RADIUS_SQUARED) {
                    continue;
                }

                /*
                 * Благодаря CinematicSafeHeightLookupMixin
                 * запрос не запускает синхронную загрузку чанка.
                 *
                 * getHeight и getHighestBlockY уже возвращают
                 * Y самого верхнего блока (heightmap вычитает 1),
                 * поэтому дополнительное -1 оставляло целый слой.
                 */
                int currentTopY =
                        level.getHeight(
                                Heightmap.Types.WORLD_SURFACE,
                                x,
                                z
                        );

                int originalTopY =
                        CinematicWorldSurfaceCache.getHighestBlockY(
                                level,
                                x,
                                z
                        );

                /*
                 * +2 — небольшой запас сверху, чтобы удалить
                 * любые блоки, появившиеся после снятия кэша.
                 */
                int maxY =
                        Math.max(
                                currentTopY,
                                originalTopY
                        ) + 2;

                maxY =
                        Math.min(
                                maxY,
                                maxWorldY
                        );

                boolean beaconColumn =
                        protectBeacon
                                && Math.abs(x - CENTER_X)
                                <= BEACON_KEEP_RADIUS
                                && Math.abs(z - CENTER_Z)
                                <= BEACON_KEEP_RADIUS;

                if (beaconColumn) {

                    maxY =
                            Math.min(
                                    maxY,
                                    beaconPlatformY - 1
                            );
                }

                if (maxY < minY) {
                    continue;
                }

                session.columns.add(
                        new ColumnTask(
                                x,
                                z,
                                minY,
                                maxY
                        )
                );
            }
        }
    }

    /*
     * ==============================================
     * ПОСТЕПЕННОЕ УНИЧТОЖЕНИЕ БЛОКОВ
     * ==============================================
     */

    private static void processColumns(
            ShatterSession session
    ) {

        long startNanos =
                System.nanoTime();

        int processedBlocks = 0;

        BlockPos.MutableBlockPos position =
                new BlockPos.MutableBlockPos();

        while (!session.columns.isEmpty()
                && processedBlocks < MAX_BLOCKS_PER_TICK) {

            if ((processedBlocks & 255) == 0
                    && System.nanoTime() - startNanos
                    >= MAX_NANOS_PER_TICK) {

                break;
            }

            ColumnTask task =
                    session.columns.peek();

            if (task.isComplete()) {

                session.columns.poll();

                continue;
            }

            position.set(
                    task.x,
                    task.nextY,
                    task.z
            );

            task.nextY++;

            processedBlocks++;

            if (session.level.getBlockState(position).isAir()) {
                continue;
            }

            if (session.level.setBlock(
                    position,
                    Blocks.AIR.defaultBlockState(),
                    2
            )) {

                session.changedBlocks++;
            }
        }
    }

    /*
     * ==============================================
     * ЗАВЕРШЕНИЕ
     * ==============================================
     */

    private static void finish(
            ServerLevel level
    ) {

        AABB bounds =
                new AABB(
                        CENTER_X - DESTRUCTION_RADIUS,
                        level.getMinY(),
                        CENTER_Z - DESTRUCTION_RADIUS,
                        CENTER_X + DESTRUCTION_RADIUS + 1.0D,
                        level.getMaxY(),
                        CENTER_Z + DESTRUCTION_RADIUS + 1.0D
                );

        /*
         * Удаляем всех временных существ,
         * но оставляем игрока и кинематографическую камеру.
         */
        List<Entity> entities =
                level.getEntitiesOfClass(
                        Entity.class,
                        bounds,
                        entity ->
                                !(entity instanceof Player)
                                        && !(entity instanceof Display.BlockDisplay)
                );

        for (Entity entity : entities) {
            entity.discard();
        }

        /*
         * Открываем пространство над маяком,
         * сохраняя платформу и его нижнюю часть.
         */
        CinematicSurfaceBeaconManager.clearSkyAbove(level);
    }

    /*
     * ==============================================
     * ПРОВЕРКИ
     * ==============================================
     */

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
                <= DESTRUCTION_RADIUS_SQUARED;
    }

    private static long chunkKey(
            int chunkX,
            int chunkZ
    ) {

        return ((long) chunkX << 32)
                ^ (chunkZ & 0xFFFFFFFFL);
    }

    /*
     * ==============================================
     * СОСТОЯНИЕ И ОСТАНОВКА
     * ==============================================
     */

    public static boolean isRunning(ServerLevel level) {

        return SESSIONS.containsKey(
                level.dimension()
        );
    }

    public static void stop(ServerLevel level) {

        ShatterSession removed =
                SESSIONS.remove(level.dimension());

        if (removed != null) {

            OneBlockPlus.LOGGER.info(
                    "Cinematic world destruction stopped. Scanned chunks: {}, queued columns: {}, removed blocks: {}.",
                    removed.scanIndex,
                    removed.columns.size(),
                    removed.changedBlocks
            );
        }
    }
}