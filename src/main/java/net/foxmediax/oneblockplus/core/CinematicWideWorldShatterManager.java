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

public final class CinematicWideWorldShatterManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int CHUNKS_PER_AXIS = 64;

    /*
     * Одна операция обрабатывает:
     * 16 x 16 x 16 = 4096 блоков.
     */
    private static final int VERTICAL_SLICE_HEIGHT = 16;

    /*
     * Только одна команда fill за серверный тик.
     */
    private static final int FILL_COMMANDS_PER_TICK = 1;

    /*
     * Незагруженные координаты быстро просматриваются,
     * но сами чанки не генерируются.
     */
    private static final int CHUNK_SCAN_BUDGET_PER_TICK = 128;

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
     * Центральные 12 x 12 чанков сохраняются
     * до отдельного этапа разрушения деревни.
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

    private static final class ChunkClearTask {

        private final int minX;
        private final int minZ;
        private final int maxY;

        private int nextY;

        private ChunkClearTask(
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

        private int scannedChunks;
        private int clearedChunks;
        private int skippedChunks;
        private int fillCommands;

        private ChunkClearTask activeTask;

        private ShatterSession(
                ServerLevel level,
                List<ChunkCoordinate> chunks
        ) {

            this.level = level;
            this.chunks = chunks;
        }
    }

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
     * Запускает разрушение внешней области.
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

        int centerChunkX =
                Math.floorDiv(CENTER_X, 16);

        int centerChunkZ =
                Math.floorDiv(CENTER_Z, 16);

        /*
         * Разрушение идёт от центра к краям.
         */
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
                "Wide world destruction started. Area: {} chunks. Bounds: X[{}, {}], Z[{}, {}].",
                chunks.size(),
                MIN_X,
                MAX_X,
                MIN_Z,
                MAX_Z
        );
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

            if (isSessionComplete(session)) {

                finish(session.level);

                iterator.remove();

                OneBlockPlus.LOGGER.info(
                        "Wide cinematic world destruction completed. Scanned: {}, cleared: {}, skipped: {}, fill commands: {}.",
                        session.scannedChunks,
                        session.clearedChunks,
                        session.skippedChunks,
                        session.fillCommands
                );
            }
        }
    }

    /**
     * Обрабатывает ограниченный объём работы за один тик.
     */
    private static void processSession(
            ShatterSession session
    ) {

        int commandBudget =
                FILL_COMMANDS_PER_TICK;

        int scanBudget =
                CHUNK_SCAN_BUDGET_PER_TICK;

        while (commandBudget > 0 && scanBudget > 0) {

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
             * Не вызываем getChunkAt():
             * незагруженные чанки не генерируются.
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
     * Создаёт задачу для уже загруженного чанка.
     */
    private static ChunkClearTask createChunkTask(
            ServerLevel level,
            ChunkCoordinate chunk
    ) {

        int minX =
                chunk.x() * 16;

        int minZ =
                chunk.z() * 16;

        /*
         * Сохраняем исходные высоты перед очисткой.
         */
        CinematicWorldSurfaceCache.captureChunk(
                level,
                chunk.x(),
                chunk.z()
        );

        int highestSurfaceY =
                level.getMinY() + 1;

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

        int clearMinY =
                level.getMinY() + 1;

        int clearMaxY =
                Math.min(
                        level.getMaxY() - 1,
                        highestSurfaceY - 1
                );

        if (clearMaxY < clearMinY) {
            return null;
        }

        return new ChunkClearTask(
                minX,
                minZ,
                clearMinY,
                clearMaxY
        );
    }

    /**
     * Очищает один вертикальный участок размером
     * не более 16 x 16 x 16 блоков.
     */
    private static void processActiveTask(
            ShatterSession session
    ) {

        ChunkClearTask task =
                session.activeTask;

        int sliceMaxY =
                Math.min(
                        task.maxY,
                        task.nextY + VERTICAL_SLICE_HEIGHT - 1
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

    private static boolean isSessionComplete(
            ShatterSession session
    ) {

        return session.chunkIndex >= session.chunks.size()
                && session.activeTask == null;
    }

    /**
     * Удаляет оставшиеся сущности во внешней области.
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

        ShatterSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session != null) {

            OneBlockPlus.LOGGER.info(
                    "Wide world destruction stopped. Scanned: {}, cleared: {}.",
                    session.scannedChunks,
                    session.clearedChunks
            );
        }
    }
}