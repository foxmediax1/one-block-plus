package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.PriorityQueue;

public final class CinematicVillageSurfaceCleanupManager {

    /*
     * Границы подготовленной площадки деревни.
     */
    private static final int MIN_X = -64;
    private static final int MAX_X = 47;

    private static final int MIN_Z = -48;
    private static final int MAX_Z = 47;

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    /*
     * Центральную площадку маяка сохраняем.
     * Её нижняя часть уже очищается общим расщеплением.
     */
    private static final int BEACON_KEEP_RADIUS = 8;

    private static final int MAX_BLOCKS_PER_TICK =
            100_000;

    private static final long MAX_NANOS_PER_TICK =
            12_000_000L;

    private static final Map<
            ResourceKey<Level>,
            CleanupSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicVillageSurfaceCleanupManager() {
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

    private static final class CleanupSession {

        private final ServerLevel level;

        private final PriorityQueue<ColumnTask> columns =
                new PriorityQueue<>(
                        Comparator.comparingLong(
                                task -> task.distanceSquared
                        )
                );

        private long changedBlocks;

        private CleanupSession(ServerLevel level) {
            this.level = level;
        }
    }

    /**
     * Регистрирует серверный обработчик один раз.
     */
    private static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicVillageSurfaceCleanupManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic village surface cleanup manager registered."
        );
    }

    /**
     * Запускает дополнительную очистку площадки деревни.
     */
    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "Village surface cleanup cancelled: wrong dimension."
            );

            return;
        }

        register();

        if (SESSIONS.containsKey(level.dimension())) {
            return;
        }

        /*
         * Получаем оригинальные высоты до удаления остатков.
         */
        CinematicWorldSurfaceCache.captureRange(
                level,
                MIN_X,
                MAX_X,
                MIN_Z,
                MAX_Z
        );

        CleanupSession session =
                new CleanupSession(level);

        int minY =
                level.getMinY();

        int maxWorldY =
                level.getMaxY() - 1;

        int beaconPlatformY =
                CinematicSurfaceBeaconManager.getPlatformY(level);

        boolean preserveBeacon =
                beaconPlatformY > minY + 8;

        int minChunkX =
                Math.floorDiv(MIN_X, 16);

        int maxChunkX =
                Math.floorDiv(MAX_X, 16);

        int minChunkZ =
                Math.floorDiv(MIN_Z, 16);

        int maxChunkZ =
                Math.floorDiv(MAX_Z, 16);

        /*
         * Работает только с уже загруженными чанками.
         * Новые чанки не генерируются.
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

                int chunkMinX =
                        chunkX * 16;

                int chunkMinZ =
                        chunkZ * 16;

                for (int x = chunkMinX;
                     x < chunkMinX + 16;
                     x++) {

                    if (x < MIN_X || x > MAX_X) {
                        continue;
                    }

                    for (int z = chunkMinZ;
                         z < chunkMinZ + 16;
                         z++) {

                        if (z < MIN_Z || z > MAX_Z) {
                            continue;
                        }

                        boolean beaconColumn =
                                preserveBeacon
                                        && Math.abs(x - CENTER_X)
                                        <= BEACON_KEEP_RADIUS
                                        && Math.abs(z - CENTER_Z)
                                        <= BEACON_KEEP_RADIUS;

                        if (beaconColumn) {
                            continue;
                        }

                        /*
                         * getHeight и getHighestBlockY уже возвращают
                         * Y самого верхнего блока, поэтому без -1.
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
                         * Берём максимальную высоту (+2 сверху):
                         * так не останутся ни исходные постройки,
                         * ни блоки, оставшиеся после бедроковой волны.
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
        }

        SESSIONS.put(
                level.dimension(),
                session
        );

        OneBlockPlus.LOGGER.info(
                "Final village surface cleanup started. Bounds: X[{}, {}], Z[{}, {}]. Queued columns: {}.",
                MIN_X,
                MAX_X,
                MIN_Z,
                MAX_Z,
                session.columns.size()
        );
    }

    /**
     * Серверный цикл.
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

            if (session.level.players().isEmpty()) {

                iterator.remove();

                continue;
            }

            processColumns(session);

            if (!session.columns.isEmpty()) {
                continue;
            }

            OneBlockPlus.LOGGER.info(
                    "Final village surface cleanup completed. Removed blocks: {}.",
                    session.changedBlocks
            );

            iterator.remove();
        }
    }

    /**
     * Удаляет все оставшиеся блоки под деревней.
     */
    private static void processColumns(
            CleanupSession session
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

    public static boolean isRunning(ServerLevel level) {

        return SESSIONS.containsKey(
                level.dimension()
        );
    }

    public static void stop(ServerLevel level) {

        CleanupSession removed =
                SESSIONS.remove(level.dimension());

        if (removed != null) {

            OneBlockPlus.LOGGER.warn(
                    "Village surface cleanup stopped. Remaining columns: {}, removed blocks: {}.",
                    removed.columns.size(),
                    removed.changedBlocks
            );
        }
    }
}