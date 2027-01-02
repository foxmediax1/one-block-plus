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
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class CinematicWideWorldShatterManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    /*
     * Внешняя область разрушения: 32 x 32 чанка (512 x 512 блоков).
     */
    private static final int CHUNKS_PER_AXIS = 32;

    /*
     * Одна операция обрабатывает:
     * 16 x 16 x 64 = 16384 блока (в пределах лимита /fill).
     */
    private static final int VERTICAL_SLICE_HEIGHT = 64;

    /*
     * Количество команд fill за серверный тик.
     */
    private static final int FILL_COMMANDS_PER_TICK = 16;

    /*
     * Сколько чанков заранее принудительно загружаются,
     * пока идёт очистка текущих.
     */
    private static final int PREFETCH_CHUNKS = 32;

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

        private final ChunkCoordinate chunk;
        private final int minX;
        private final int minZ;
        private final int maxY;

        private int nextY;

        private ChunkClearTask(
                ChunkCoordinate chunk,
                int minX,
                int minZ,
                int minY,
                int maxY
        ) {

            this.chunk = chunk;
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

        private final Set<ChunkCoordinate> forcedChunks =
                new HashSet<>();

        private int chunkIndex;

        private int scannedChunks;
        private int clearedChunks;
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

                finish(session);

                iterator.remove();

                OneBlockPlus.LOGGER.info(
                        "Wide cinematic world destruction completed. Cleared: {}, fill commands: {}.",
                        session.clearedChunks,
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

        prefetchChunks(session);

        int commandBudget =
                FILL_COMMANDS_PER_TICK;

        while (commandBudget > 0) {

            if (session.activeTask == null) {

                if (session.chunkIndex >= session.chunks.size()) {
                    break;
                }

                ChunkCoordinate chunk =
                        session.chunks.get(
                                session.chunkIndex
                        );

                /*
                 * Чанк мог ещё не успеть загрузиться
                 * после принудительной загрузки.
                 */
                if (!session.level.hasChunk(
                        chunk.x(),
                        chunk.z()
                )) {
                    break;
                }

                session.chunkIndex++;
                session.scannedChunks++;

                session.activeTask =
                        createChunkTask(
                                session.level,
                                chunk
                        );

                if (session.activeTask == null) {
                    session.clearedChunks++;
                    continue;
                }
            }

            processActiveTask(session);

            commandBudget--;
            session.fillCommands++;

            if (session.activeTask.isComplete()) {

                ChunkCoordinate completedChunk =
                        session.activeTask.chunk;

                session.activeTask = null;
                session.clearedChunks++;

                session.level.setChunkForced(
                        completedChunk.x(),
                        completedChunk.z(),
                        false
                );

                session.forcedChunks.remove(completedChunk);
            }
        }
    }

    /**
     * Заранее принудительно загружает чанки,
     * чтобы они успели сгенерироваться.
     */
    private static void prefetchChunks(
            ShatterSession session
    ) {

        int prefetchEnd =
                Math.min(
                        session.chunks.size(),
                        session.chunkIndex + PREFETCH_CHUNKS
                );

        for (int index = session.chunkIndex;
             index < prefetchEnd;
             index++) {

            ChunkCoordinate chunk =
                    session.chunks.get(index);

            if (session.forcedChunks.add(chunk)) {

                session.level.setChunkForced(
                        chunk.x(),
                        chunk.z(),
                        true
                );
            }
        }
    }

    /**
     * Создаёт задачу очистки всего столбца чанка.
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

        /*
         * Очищается вся высота мира по оси Y:
         * от нижней границы до самой верхней.
         */
        int clearMinY =
                level.getMinY();

        int clearMaxY =
                level.getMaxY() - 1;

        if (clearMaxY < clearMinY) {
            return null;
        }

        return new ChunkClearTask(
                chunk,
                minX,
                minZ,
                clearMinY,
                clearMaxY
        );
    }

    /**
     * Очищает один вертикальный участок размером
     * не более 16 x 16 x 64 блока.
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
     * Удаляет оставшиеся сущности во внешней области
     * и освобождает принудительно загруженные чанки.
     * Игроки и BlockDisplay сохраняются.
     */
    private static void finish(ShatterSession session) {

        releaseForcedChunks(session);

        ServerLevel level = session.level;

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

    private static void releaseForcedChunks(
            ShatterSession session
    ) {

        for (ChunkCoordinate chunk : session.forcedChunks) {

            session.level.setChunkForced(
                    chunk.x(),
                    chunk.z(),
                    false
            );
        }

        session.forcedChunks.clear();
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

            releaseForcedChunks(session);

            OneBlockPlus.LOGGER.info(
                    "Wide world destruction stopped. Scanned: {}, cleared: {}.",
                    session.scannedChunks,
                    session.clearedChunks
            );
        }
    }
}