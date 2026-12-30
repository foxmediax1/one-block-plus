package net.foxmediax.oneblockplus.core;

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
import net.minecraft.world.level.levelgen.Heightmap;

import net.minecraft.world.phys.AABB;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class CinematicFastWorldShatterManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    /*
     * Радиус соответствует области,
     * которую загружает CinematicWorldBuildManager.
     */
    private static final int CHUNK_LOAD_RADIUS = 88;

    private static final int MIN_CHUNK_X =
            Math.floorDiv(
                    CENTER_X - CHUNK_LOAD_RADIUS,
                    16
            );

    private static final int MAX_CHUNK_X =
            Math.floorDiv(
                    CENTER_X + CHUNK_LOAD_RADIUS,
                    16
            );

    private static final int MIN_CHUNK_Z =
            Math.floorDiv(
                    CENTER_Z - CHUNK_LOAD_RADIUS,
                    16
            );

    private static final int MAX_CHUNK_Z =
            Math.floorDiv(
                    CENTER_Z + CHUNK_LOAD_RADIUS,
                    16
            );

    /*
     * Центральную площадку радиусом 8 блоков
     * сохраняем для маяка и камеры.
     */
    private static final int KEEP_RADIUS = 8;

    /*
     * Ограничиваем обработку одного тика.
     * Это не даёт уничтожению остановить сервер.
     */
    private static final int MAX_BLOCKS_PER_TICK = 50_000;

    private static final long MAX_NANOS_PER_TICK =
            12_000_000L;

    private static final int MIN_X =
            MIN_CHUNK_X * 16;

    private static final int MAX_X =
            MAX_CHUNK_X * 16 + 15;

    private static final int MIN_Z =
            MIN_CHUNK_Z * 16;

    private static final int MAX_Z =
            MAX_CHUNK_Z * 16 + 15;

    private static final Map<
            ResourceKey<Level>,
            ShatterSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicFastWorldShatterManager() {
    }

    /*
     * ==============================================
     * ЗАДАЧА ОЧИСТКИ ОДНОЙ КОЛОНКИ
     * ==============================================
     */

    private static final class ColumnTask {

        private final int x;
        private final int z;

        private final int maxY;

        private int nextY;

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
        }

        private boolean isComplete() {
            return nextY > maxY;
        }
    }

    /*
     * ==============================================
     * СЕССИЯ УНИЧТОЖЕНИЯ
     * ==============================================
     */

    private static final class ShatterSession {

        private final ServerLevel level;

        private final List<ColumnTask> columns;

        private int columnIndex;

        private long changedBlocks;

        private ShatterSession(
                ServerLevel level,
                List<ColumnTask> columns
        ) {

            this.level = level;
            this.columns = columns;
        }

        private boolean isComplete() {
            return columnIndex >= columns.size();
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
                CinematicFastWorldShatterManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Progressive cinematic world shatter manager registered."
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

        long startTime =
                System.nanoTime();

        List<ColumnTask> tasks =
                createColumnTasks(level);

        SESSIONS.put(
                level.dimension(),
                new ShatterSession(
                        level,
                        tasks
                )
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic world destruction started. Loaded columns: {}, preparation: {} ms.",
                tasks.size(),
                (System.nanoTime() - startTime) / 1_000_000L
        );
    }

    /*
     * ==============================================
     * СОЗДАНИЕ СПИСКА КОЛОНОК
     * ==============================================
     */

    private static List<ColumnTask> createColumnTasks(
            ServerLevel level
    ) {

        List<ColumnTask> tasks =
                new ArrayList<>(144 * 256);

        int minY =
                level.getMinY();

        int maxWorldY =
                level.getMaxY() - 1;

        for (int chunkX = MIN_CHUNK_X;
             chunkX <= MAX_CHUNK_X;
             chunkX++) {

            for (int chunkZ = MIN_CHUNK_Z;
                 chunkZ <= MAX_CHUNK_Z;
                 chunkZ++) {

                /*
                 * Не загружаем новые чанки ради разрушения.
                 */
                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }

                /*
                 * Используем кеш исходной поверхности,
                 * если он был создан до заражения бедроком.
                 */
                CinematicWorldSurfaceCache.captureChunk(
                        level,
                        chunkX,
                        chunkZ
                );

                int chunkMinX =
                        chunkX * 16;

                int chunkMinZ =
                        chunkZ * 16;

                for (int localX = 0;
                     localX < 16;
                     localX++) {

                    for (int localZ = 0;
                         localZ < 16;
                         localZ++) {

                        int x =
                                chunkMinX + localX;

                        int z =
                                chunkMinZ + localZ;

                        /*
                         * Центральную площадку не уничтожаем.
                         */
                        if (Math.abs(x - CENTER_X) <= KEEP_RADIUS
                                && Math.abs(z - CENTER_Z) <= KEEP_RADIUS) {

                            continue;
                        }

                        int currentTopY =
                                level.getHeight(
                                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                        x,
                                        z
                                ) - 1;

                        int originalTopY =
                                CinematicWorldSurfaceCache.getHighestBlockY(
                                        level,
                                        x,
                                        z
                                ) - 1;

                        /*
                         * Берём самую высокую из исходной
                         * и текущей поверхностей.
                         *
                         * Это позволяет очистить и старый рельеф,
                         * и блоки заражения бедроком.
                         */
                        int maxY =
                                Math.max(
                                        currentTopY,
                                        originalTopY
                                );

                        maxY =
                                Math.min(
                                        maxWorldY,
                                        maxY
                                );

                        if (maxY < minY) {
                            continue;
                        }

                        tasks.add(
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

        /*
         * Сначала очищаем область около центра,
         * затем постепенно распространяемся к краям.
         */
        tasks.sort(
                Comparator.comparingLong(task -> {

                    long dx =
                            task.x - CENTER_X;

                    long dz =
                            task.z - CENTER_Z;

                    return dx * dx + dz * dz;
                })
        );

        return tasks;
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

            processSession(session);

            if (session.isComplete()) {

                finish(session.level);

                OneBlockPlus.LOGGER.info(
                        "Cinematic world destruction completed. Columns: {}, removed blocks: {}.",
                        session.columns.size(),
                        session.changedBlocks
                );

                iterator.remove();
            }
        }
    }

    /*
     * ==============================================
     * ПАКЕТНАЯ ОЧИСТКА
     * ==============================================
     */

    private static void processSession(
            ShatterSession session
    ) {

        long startNanos =
                System.nanoTime();

        int processedBlocks = 0;

        BlockPos.MutableBlockPos position =
                new BlockPos.MutableBlockPos();

        while (session.columnIndex < session.columns.size()
                && processedBlocks < MAX_BLOCKS_PER_TICK) {

            if ((processedBlocks & 255) == 0
                    && System.nanoTime() - startNanos
                    >= MAX_NANOS_PER_TICK) {

                break;
            }

            ColumnTask task =
                    session.columns.get(
                            session.columnIndex
                    );

            if (task.isComplete()) {

                session.columnIndex++;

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

            /*
             * Флаг 2 обновляет клиента,
             * но не запускает лишние соседние обновления.
             */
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
     * ЗАВЕРШЕНИЕ УНИЧТОЖЕНИЯ
     * ==============================================
     */

    private static void finish(
            ServerLevel level
    ) {

        AABB bounds =
                new AABB(
                        MIN_X,
                        level.getMinY(),
                        MIN_Z,
                        MAX_X + 1.0D,
                        level.getMaxY(),
                        MAX_Z + 1.0D
                );

        /*
         * Удаляем жителей, животных, эндерменов,
         * метеоритные и другие временные сущности.
         *
         * Игрок и BlockDisplay камеры сохраняются.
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
         * чтобы его луч оставался видимым.
         */
        CinematicSurfaceBeaconManager.clearSkyAbove(level);
    }

    /*
     * ==============================================
     * СОСТОЯНИЕ
     * ==============================================
     */

    public static boolean isRunning(ServerLevel level) {

        return SESSIONS.containsKey(
                level.dimension()
        );
    }

    public static void stop(ServerLevel level) {

        ShatterSession removed =
                SESSIONS.remove(
                        level.dimension()
                );

        if (removed != null) {

            OneBlockPlus.LOGGER.info(
                    "Cinematic world destruction stopped. Processed columns: {}, removed blocks: {}.",
                    removed.columnIndex,
                    removed.changedBlocks
            );
        }
    }
}