package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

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

public final class CinematicFastWorldShatterManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int MIN_CHUNK_X = -33;
    private static final int MAX_CHUNK_X = 30;

    private static final int MIN_CHUNK_Z = -31;
    private static final int MAX_CHUNK_Z = 32;

    /*
     * 16 * 16 * 127 = 32512 блоков.
     * Это безопасно укладывается в лимит fill.
     */
    private static final int SLICE_HEIGHT = 127;

    /*
     * Сколько команд очистки выполняется за один серверный тик.
     */
    private static final int COMMANDS_PER_TICK = 6;

    /*
     * Сколько чанков максимум проверяется за один тик.
     */
    private static final int CHUNKS_PER_TICK = 1024;

    private static final int MIN_X = MIN_CHUNK_X * 16;
    private static final int MAX_X = MAX_CHUNK_X * 16 + 15;

    private static final int MIN_Z = MIN_CHUNK_Z * 16;
    private static final int MAX_Z = MAX_CHUNK_Z * 16 + 15;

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

    private static final class ChunkTask {

        private final int minX;
        private final int minZ;

        private final int maxY;

        private int nextY;

        private ChunkTask(
                int minX,
                int minZ,
                int minY,
                int maxY
        ) {

            this.minX = minX;
            this.minZ = minZ;

            this.nextY = minY;
            this.maxY = maxY;
        }

        private boolean isComplete() {
            return nextY > maxY;
        }
    }

    private static final class ShatterSession {

        private final ServerLevel level;

        private final List<ChunkCoordinate> chunks;

        private int chunkIndex;

        private ChunkTask activeTask;

        private int scannedChunks;
        private int clearedChunks;
        private int skippedChunks;
        private int fillCommands;

        private ShatterSession(
                ServerLevel level,
                List<ChunkCoordinate> chunks
        ) {

            this.level = level;
            this.chunks = chunks;
        }

        private boolean isComplete() {
            return chunkIndex >= chunks.size()
                    && activeTask == null;
        }
    }

    private static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicFastWorldShatterManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic fast world shatter manager registered."
        );
    }

    /**
     * Запускает ускоренную очистку области 64x64 чанка.
     */
    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "Fast world shatter cancelled: wrong dimension."
            );

            return;
        }

        register();

        if (SESSIONS.containsKey(level.dimension())) {
            return;
        }

        List<ChunkCoordinate> chunks =
                createChunkOrder();

        SESSIONS.put(
                level.dimension(),
                new ShatterSession(
                        level,
                        chunks
                )
        );

        OneBlockPlus.LOGGER.info(
                "Fast cinematic world destruction started. Area: 64x64 chunks."
        );
    }

    /**
     * Сортирует чанки от центра к краям.
     */
    private static List<ChunkCoordinate> createChunkOrder() {

        List<ChunkCoordinate> chunks =
                new ArrayList<>(64 * 64);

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
                        "Fast cinematic world destruction completed. Scanned: {}, cleared: {}, skipped: {}, fill commands: {}.",
                        session.scannedChunks,
                        session.clearedChunks,
                        session.skippedChunks,
                        session.fillCommands
                );

                iterator.remove();
            }
        }
    }

    /**
     * Обрабатывает чанки и выполняет ограниченное
     * количество fill-команд за один тик.
     */
    private static void processSession(
            ShatterSession session
    ) {

        int commandBudget =
                COMMANDS_PER_TICK;

        int scanBudget =
                CHUNKS_PER_TICK;

        while (commandBudget > 0
                && scanBudget > 0) {

            if (session.activeTask != null) {

                processActiveTask(session);

                commandBudget--;
                session.fillCommands++;

                if (session.activeTask.isComplete()) {

                    session.activeTask = null;

                    session.clearedChunks++;
                }

                continue;
            }

            if (session.chunkIndex >= session.chunks.size()) {
                break;
            }

            ChunkCoordinate chunk =
                    session.chunks.get(
                            session.chunkIndex++
                    );

            session.scannedChunks++;
            scanBudget--;

            /*
             * Не вызываем getChunkAt().
             * Незагруженные чанки не генерируются.
             */
            if (!session.level.hasChunk(
                    chunk.x(),
                    chunk.z()
            )) {

                session.skippedChunks++;

                continue;
            }

            session.activeTask =
                    createChunkTask(
                            session.level,
                            chunk
                    );

            if (session.activeTask == null) {
                session.clearedChunks++;
            }
        }
    }

    /**
     * Создаёт задачу очистки для одного загруженного чанка.
     */
    private static ChunkTask createChunkTask(
            ServerLevel level,
            ChunkCoordinate chunk
    ) {

        /*
         * Сохраняем исходную высоту до удаления блоков.
         */
        CinematicWorldSurfaceCache.captureChunk(
                level,
                chunk.x(),
                chunk.z()
        );

        int minX =
                chunk.x() * 16;

        int minZ =
                chunk.z() * 16;

        int highestSurfaceY =
                level.getMinY();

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

        int minY =
                level.getMinY();

        /*
         * Очищаем до исходной верхней границы,
         * не затрагивая маяк над поверхностью.
         */
        int maxY =
                Math.min(
                        level.getMaxY() - 1,
                        highestSurfaceY - 1
                );

        if (maxY < minY) {
            return null;
        }

        return new ChunkTask(
                minX,
                minZ,
                minY,
                maxY
        );
    }

    /**
     * Очищает один вертикальный участок размером 16x16x127.
     */
    private static void processActiveTask(
            ShatterSession session
    ) {

        ChunkTask task =
                session.activeTask;

        int sliceMaxY =
                Math.min(
                        task.maxY,
                        task.nextY + SLICE_HEIGHT - 1
                );

        String command =
                String.format(
                        Locale.ROOT,
                        "fill %d %d %d %d %d %d minecraft:air replace",
                        task.minX,
                        task.nextY,
                        task.minZ,
                        task.minX + 15,
                        sliceMaxY,
                        task.minZ + 15
                );

        executeCommand(
                session.level,
                command
        );

        task.nextY =
                sliceMaxY + 1;
    }

    /**
     * Удаляет оставшиеся сущности в разрушенной области.
     * Игроки и BlockDisplay сохраняются.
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

    public static boolean isRunning(ServerLevel level) {
        return SESSIONS.containsKey(level.dimension());
    }

    public static void stop(ServerLevel level) {

        ShatterSession removed =
                SESSIONS.remove(level.dimension());

        if (removed != null) {

            OneBlockPlus.LOGGER.info(
                    "Fast cinematic world destruction stopped. Scanned: {}, cleared: {}.",
                    removed.scannedChunks,
                    removed.clearedChunks
            );
        }
    }
}