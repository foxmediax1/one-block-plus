package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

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
     * 64 x 64 = 4096 чанков.
     */
    private static final int CHUNKS_PER_AXIS = 64;

    /*
     * Восемь чанков за серверный тик.
     */
    private static final int CHUNKS_PER_TICK = 8;

    /*
     * Один fill обрабатывает объём:
     *
     * 16 x 16 x 128 = 32768 блоков.
     */
    private static final int CLEAR_BELOW_SURFACE = 32;
    private static final int CLEAR_HEIGHT = 128;

    /*
     * Границы области 64 x 64 чанка.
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
     * Границы основной области, которая уже очищается
     * CinematicWorldShatterManager.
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
     * Регистрирует серверный обработчик.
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
     * Запускает расширенное уничтожение мира.
     */
    public static void start(
            ServerLevel level
    ) {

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

        for (int chunkX = MIN_CHUNK_X;
             chunkX <= MAX_CHUNK_X;
             chunkX++) {

            for (int chunkZ = MIN_CHUNK_Z;
                 chunkZ <= MAX_CHUNK_Z;
                 chunkZ++) {

                /*
                 * Центральные 144 чанка пропускаем.
                 */
                boolean isCoreChunk =
                        chunkX >= CORE_MIN_CHUNK_X
                                && chunkX <= CORE_MAX_CHUNK_X
                                && chunkZ >= CORE_MIN_CHUNK_Z
                                && chunkZ <= CORE_MAX_CHUNK_Z;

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
         * Сначала очищаем внешнюю границу рядом с деревней,
         * затем постепенно переходим к дальним чанкам.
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
    private static void tick(
            MinecraftServer server
    ) {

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

                finish(
                        session.level
                );

                iterator.remove();

                OneBlockPlus.LOGGER.info(
                        "Wide cinematic world destruction completed."
                );
            }
        }
    }

    /**
     * Удаляет видимую часть одного чанка.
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
         * Загружаем чанк непосредственно перед очисткой.
         */
        level.getChunkAt(
                new BlockPos(
                        minX + 8,
                        level.getMinY() + 1,
                        minZ + 8
                )
        );

        /*
         * Берём самую низкую из пяти контрольных точек.
         *
         * Благодаря этому очистка покрывает не только
         * верхушки рельефа, но и низкие участки.
         */
        int surfaceY = Math.min(
                getSurface(level, minX + 1, minZ + 1),
                Math.min(
                        getSurface(level, minX + 14, minZ + 1),
                        Math.min(
                                getSurface(level, minX + 1, minZ + 14),
                                Math.min(
                                        getSurface(level, minX + 14, minZ + 14),
                                        getSurface(level, minX + 8, minZ + 8)
                                )
                        )
                )
        );

        int clearMinY =
                Math.max(
                        level.getMinY() + 1,
                        surfaceY - CLEAR_BELOW_SURFACE
                );

        int clearMaxY =
                Math.min(
                        level.getMaxY() - 1,
                        clearMinY + CLEAR_HEIGHT - 1
                );

        if (clearMaxY < clearMinY) {
            return;
        }

        String command =
                String.format(
                        Locale.ROOT,
                        "fill %d %d %d %d %d %d minecraft:air replace",
                        minX,
                        clearMinY,
                        minZ,
                        minX + 15,
                        clearMaxY,
                        minZ + 15
                );

        executeCommand(
                level,
                command
        );
    }

    private static int getSurface(
            ServerLevel level,
            int x,
            int z
    ) {

        return level.getHeight(
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                x,
                z
        );
    }

    /**
     * Удаляет оставшиеся сущности во всей области.
     *
     * Игроки и BlockDisplay сохраняются.
     * Это необходимо для камеры и анимированного блока.
     */
    private static void finish(
            ServerLevel level
    ) {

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
     * Аварийная остановка.
     */
    public static void stop(
            ServerLevel level
    ) {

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