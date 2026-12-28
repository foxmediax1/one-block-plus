package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;

import net.minecraft.world.level.Level;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class CinematicWideWorldShatterManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    /*
     * Общая область: 64 x 64 чанка.
     * Всего 4096 чанков.
     */
    private static final int CHUNKS_PER_AXIS = 64;

    /*
     * Три чанка за один серверный тик.
     */
    private static final int CHUNKS_PER_TICK = 3;

    /*
     * Границы внешней области.
     */
    private static final int MIN_CHUNK_X =
            Math.floorDiv(CENTER_X, 16) - 31;

    private static final int MAX_CHUNK_X =
            MIN_CHUNK_X + CHUNKS_PER_AXIS - 1;

    private static final int MIN_CHUNK_Z =
            Math.floorDiv(CENTER_Z, 16) - 31;

    private static final int MAX_CHUNK_Z =
            MIN_CHUNK_Z + CHUNKS_PER_AXIS - 1;

    private static final int MIN_X =
            MIN_CHUNK_X * 16;

    private static final int MAX_X =
            MAX_CHUNK_X * 16 + 15;

    private static final int MIN_Z =
            MIN_CHUNK_Z * 16;

    private static final int MAX_Z =
            MAX_CHUNK_Z * 16 + 15;

    /*
     * Центральная область 12 x 12 чанков.
     *
     * Её пока не трогаем:
     * там находится деревня, которую должны разрушить
     * метеориты и эндермены.
     */
    private static final int CORE_MIN_CHUNK_X =
            Math.floorDiv(-112, 16);

    private static final int CORE_MAX_CHUNK_X =
            Math.floorDiv(79, 16);

    private static final int CORE_MIN_CHUNK_Z =
            Math.floorDiv(-96, 16);

    private static final int CORE_MAX_CHUNK_Z =
            Math.floorDiv(95, 16);

    private static final Map<
            ResourceKey<Level>,
            ShatterSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicWideWorldShatterManager() {
    }

    private record ChunkCoordinate(
            int x,
            int z
    ) {
    }

    private static final class ShatterSession {

        private final ServerLevel level;

        private final List<ChunkCoordinate> chunks;

        private int chunkIndex;

        private ShatterSession(
                ServerLevel level,
                List<ChunkCoordinate> chunks
        ) {
            this.level = level;
            this.chunks = chunks;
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
                CinematicWideWorldShatterManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic wide world shatter manager registered."
        );
    }

    /**
     * Запускает уничтожение внешней области.
     */
    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            OneBlockPlus.LOGGER.warn(
                    "Wide world shatter cancelled: wrong dimension."
            );

            return;
        }

        register();

        if (SESSIONS.containsKey(level.dimension())) {
            OneBlockPlus.LOGGER.warn(
                    "Wide world shatter is already active."
            );

            return;
        }

        List<ChunkCoordinate> chunks =
                new ArrayList<>(
                        CHUNKS_PER_AXIS * CHUNKS_PER_AXIS - 144
                );

        /*
         * Формируем список чанков внешнего мира.
         */
        for (int chunkX = MIN_CHUNK_X;
             chunkX <= MAX_CHUNK_X;
             chunkX++) {

            for (int chunkZ = MIN_CHUNK_Z;
                 chunkZ <= MAX_CHUNK_Z;
                 chunkZ++) {

                boolean isCoreChunk =
                        chunkX >= CORE_MIN_CHUNK_X
                                && chunkX <= CORE_MAX_CHUNK_X
                                && chunkZ >= CORE_MIN_CHUNK_Z
                                && chunkZ <= CORE_MAX_CHUNK_Z;

                /*
                 * Центральную деревню пока сохраняем.
                 */
                if (isCoreChunk) {
                    continue;
                }

                chunks.add(
                        new ChunkCoordinate(
                                chunkX,
                                chunkZ
                        )
                );
            }
        }

        /*
         * Сортируем чанки по расстоянию от деревни.
         *
         * Поэтому разрушение постепенно расширяется
         * от центральной области к дальним краям.
         */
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

        ShatterSession session =
                new ShatterSession(
                        level,
                        List.copyOf(chunks)
                );

        SESSIONS.put(
                level.dimension(),
                session
        );

        OneBlockPlus.LOGGER.info(
                "Wide world destruction started. Chunks: {}. Bounds: X[{}, {}], Z[{}, {}].",
                chunks.size(),
                MIN_X,
                MAX_X,
                MIN_Z,
                MAX_Z
        );
    }

    /**
     * Главный серверный цикл.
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

            int processed = 0;

            while (session.chunkIndex < session.chunks.size()
                    && processed < CHUNKS_PER_TICK) {

                ChunkCoordinate chunk =
                        session.chunks.get(
                                session.chunkIndex++
                        );

                try {

                    clearChunk(
                            session.level,
                            chunk
                    );

                } catch (RuntimeException exception) {

                    OneBlockPlus.LOGGER.error(
                            "Could not clear cinematic chunk {}, {}.",
                            chunk.x(),
                            chunk.z(),
                            exception
                    );
                }

                processed++;
            }

            if (session.chunkIndex >= session.chunks.size()) {

                finish(session.level);

                iterator.remove();

                OneBlockPlus.LOGGER.info(
                        "Wide cinematic world destruction completed."
                );
            }
        }
    }

    /**
     * Уничтожает один чанк.
     */
    private static void clearChunk(
            ServerLevel level,
            ChunkCoordinate chunk
    ) {

        int minX =
                chunk.x() * 16;

        int minZ =
                chunk.z() * 16;

        /*
         * Загружаем чанк перед чтением исходных высот.
         */
        level.getChunkAt(
                new BlockPos(
                        minX + 8,
                        Math.max(
                                level.getMinY() + 1,
                                level.getSeaLevel()
                        ),
                        minZ + 8
                )
        );

        /*
         * Сохраняем исходную поверхность до удаления блоков.
         */
        CinematicWorldSurfaceCache.captureChunk(
                level,
                chunk.x(),
                chunk.z()
        );

        int highestSurfaceY =
                level.getMinY() + 1;

        /*
         * Проверяем все 256 столбцов чанка.
         *
         * Учитываются:
         * - деревья;
         * - крыши домов;
         * - холмы;
         * - высокие горы;
         * - выступающие части построек.
         */
        for (int x = minX; x < minX + 16; x++) {

            for (int z = minZ; z < minZ + 16; z++) {

                highestSurfaceY = Math.max(
                        highestSurfaceY,
                        CinematicWorldSurfaceCache.getHighestBlockY(
                                level,
                                x,
                                z
                        )
                );
            }
        }

        /*
         * Начинаем с нижней границы мира.
         * Нижний защитный слой измерения сохраняется.
         */
        int clearMinY =
                level.getMinY() + 1;

        int clearMaxY =
                Math.min(
                        level.getMaxY() - 1,
                        highestSurfaceY
                );

        if (clearMaxY < clearMinY) {
            return;
        }

        /*
         * Максимальный объём одной команды:
         *
         * 16 x 16 x 128 = 32768 блоков.
         *
         * Поэтому высокий чанк очищается несколькими
         * последовательными вертикальными участками.
         */
        while (clearMinY <= clearMaxY) {

            int sliceMaxY =
                    Math.min(
                            clearMaxY,
                            clearMinY + 127
                    );

            String command =
                    String.format(
                            Locale.ROOT,
                            "fill %d %d %d %d %d %d minecraft:air replace",
                            minX,
                            clearMinY,
                            minZ,
                            minX + 15,
                            sliceMaxY,
                            minZ + 15
                    );

            executeCommand(
                    level,
                    command
            );

            clearMinY =
                    sliceMaxY + 1;
        }
    }

    /**
     * Удаляет оставшиеся сущности во всей внешней области.
     *
     * Игроки и BlockDisplay сохраняются.
     * BlockDisplay необходимы для камеры и финального блока.
     */
    private static void finish(ServerLevel level) {

        String command =
                String.format(
                        Locale.ROOT,
                        "kill @e[x=%d,z=%d,dx=%d,dz=%d,type=!minecraft:player,type=!minecraft:block_display]",
                        MIN_X,
                        MIN_Z,
                        MAX_X - MIN_X,
                        MAX_Z - MIN_Z
                );

        executeCommand(
                level,
                command
        );
    }

    /**
     * Выполняет команду в измерении кат-сцены.
     */
    private static void executeCommand(
            ServerLevel level,
            String command
    ) {

        var source =
                level.getServer()
                        .createCommandSourceStack()
                        .withLevel(level)
                        .withPermission(
                                PermissionSet.ALL_PERMISSIONS
                        );

        level.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        command
                );
    }

    /**
     * Проверяет, продолжается ли очистка внешней области.
     */
    public static boolean isRunning(ServerLevel level) {
        return SESSIONS.containsKey(level.dimension());
    }

    /**
     * Аварийная остановка.
     */
    public static void stop(ServerLevel level) {

        ShatterSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session != null) {

            OneBlockPlus.LOGGER.info(
                    "Wide world destruction stopped."
            );
        }
    }
}