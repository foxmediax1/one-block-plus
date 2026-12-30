package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;

import net.minecraft.resources.ResourceKey;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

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
     * Один участок очистки:
     * 16 x 16 x 64 = 16384 блока.
     *
     * Лимит команды fill не превышается.
     */
    private static final int SLICE_HEIGHT = 64;

    /*
     * Сколько команд очистки выполняется за один тик.
     *
     * Это значительно быстрее прежней схемы,
     * где на внешний чанк уходила одна команда за тик.
     */
    private static final int FILL_COMMANDS_PER_TICK = 24;

    /*
     * Ограничиваем проверку координат чанков,
     * чтобы не обходить все 4096 координат за один тик.
     */
    private static final int CHUNK_SCAN_BUDGET_PER_TICK = 512;

    private static final String SHATTER_TAG =
            "oneblockplus_cinematic_shatter";

    private static final Map<
            ResourceKey<Level>,
            ShatterSession
            > SESSIONS = new HashMap<>();

    private static final List<ChunkCoordinate> ORDERED_CHUNKS =
            createChunkOrder();

    private static boolean registered;

    private CinematicFastWorldShatterManager() {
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

        private int chunkIndex;

        private ChunkClearTask activeTask;

        private int scannedChunks;
        private int clearedChunks;
        private int skippedChunks;
        private int fillCommands;

        private ShatterSession(ServerLevel level) {
            this.level = level;
        }

        private boolean isComplete() {
            return chunkIndex >= ORDERED_CHUNKS.size()
                    && activeTask == null;
        }
    }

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
     * Запускает быструю очистку всей области обзора 64 x 64 чанка.
     *
     * Очищаются только уже загруженные чанки.
     * Новые чанки не генерируются.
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

            OneBlockPlus.LOGGER.warn(
                    "Fast world shatter is already active."
            );

            return;
        }

        ShatterSession session =
                new ShatterSession(level);

        SESSIONS.put(
                level.dimension(),
                session
        );

        Vec3 center =
                new Vec3(
                        CENTER_X + 0.5D,
                        level.getSeaLevel() + 2.0D,
                        CENTER_Z + 0.5D
                );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                center,
                90,
                5.0D,
                3.0D,
                5.0D,
                0.22D
        );

        sendParticles(
                level,
                ParticleTypes.ELECTRIC_SPARK,
                center,
                65,
                4.0D,
                3.0D,
                4.0D,
                0.18D
        );

        sendParticles(
                level,
                ParticleTypes.CLOUD,
                center,
                45,
                5.0D,
                2.0D,
                5.0D,
                0.12D
        );

        OneBlockPlus.LOGGER.info(
                "Fast world shattering started. Area: 64 x 64 chunks."
        );
    }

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

            processSession(session);

            if (session.isComplete()) {

                finish(session.level);

                OneBlockPlus.LOGGER.info(
                        "Fast world shattering completed. "
                                + "Scanned: {}, cleared: {}, skipped: {}, fill commands: {}.",
                        session.scannedChunks,
                        session.clearedChunks,
                        session.skippedChunks,
                        session.fillCommands
                );

                iterator.remove();
            }
        }
    }

    private static void processSession(
            ShatterSession session
    ) {

        int commandBudget =
                FILL_COMMANDS_PER_TICK;

        int scanBudget =
                CHUNK_SCAN_BUDGET_PER_TICK;

        while (commandBudget > 0
                && scanBudget > 0) {

            if (session.activeTask != null) {

                processActiveTask(session);

                commandBudget--;
                session.fillCommands++;

                if (session.activeTask.isComplete()) {

                    session.clearedChunks++;

                    emitCollapsePulse(
                            session,
                            session.activeTask
                    );

                    session.activeTask = null;
                }

                continue;
            }

            if (session.chunkIndex >= ORDERED_CHUNKS.size()) {
                break;
            }

            ChunkCoordinate chunk =
                    ORDERED_CHUNKS.get(
                            session.chunkIndex++
                    );

            session.scannedChunks++;
            scanBudget--;

            /*
             * Не вызываем getChunkAt().
             * Незагруженные чанки пропускаются,
             * а не создаются заново.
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
     * Создаёт задачу очистки уже загруженного чанка.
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
         * Сохраняем исходную высоту поверхности
         * до удаления блоков.
         */
        CinematicWorldSurfaceCache.captureChunk(
                level,
                chunk.x(),
                chunk.z()
        );

        int highestY =
                level.getMinY();

        for (int x = minX; x < minX + 16; x++) {

            for (int z = minZ; z < minZ + 16; z++) {

                int surfaceY =
                        level.getHeight(
                                Heightmap.Types.WORLD_SURFACE,
                                x,
                                z
                        ) - 1;

                highestY = Math.max(
                        highestY,
                        surfaceY
                );
            }
        }

        int minY =
                level.getMinY();

        int maxY =
                Math.min(
                        level.getMaxY() - 1,
                        highestY
                );

        if (maxY < minY) {
            return null;
        }

        return new ChunkClearTask(
                minX,
                minZ,
                minY,
                maxY
        );
    }

    /**
     * Удаляет один вертикальный слой чанка.
     */
    private static void processActiveTask(
            ShatterSession session
    ) {

        ChunkClearTask task =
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

    private static void emitCollapsePulse(
            ShatterSession session,
            ChunkClearTask task
    ) {

        if (session.clearedChunks % 8 != 0) {
            return;
        }

        Vec3 position =
                new Vec3(
                        task.minX + 8.0D,
                        task.maxY + 1.5D,
                        task.minZ + 8.0D
                );

        sendParticles(
                session.level,
                ParticleTypes.CLOUD,
                position,
                7,
                2.0D,
                1.0D,
                2.0D,
                0.08D
        );

        sendParticles(
                session.level,
                ParticleTypes.PORTAL,
                position,
                5,
                1.5D,
                1.0D,
                1.5D,
                0.12D
        );
    }

    /**
     * Удаляет все оставшиеся сущности внутри области.
     *
     * Игроки и BlockDisplay сохраняются, поскольку
     * BlockDisplay используется кинематографической камерой.
     */
    private static void finish(
            ServerLevel level
    ) {

        String command =
                String.format(
                        Locale.ROOT,
                        "kill @e[x=%d,z=%d,dx=%d,dz=%d,type=!minecraft:player,type=!minecraft:block_display]",
                        MIN_CHUNK_X * 16,
                        MIN_CHUNK_Z * 16,
                        (MAX_CHUNK_X - MIN_CHUNK_X + 1) * 16 - 1,
                        (MAX_CHUNK_Z - MIN_CHUNK_Z + 1) * 16 - 1
                );

        executeCommand(
                level,
                command
        );

        Vec3 center =
                new Vec3(
                        CENTER_X + 0.5D,
                        level.getMinY() + 3.0D,
                        CENTER_Z + 0.5D
                );

        sendParticles(
                level,
                ParticleTypes.FLASH,
                center,
                1,
                0.0D,
                0.0D,
                0.0D,
                0.0D
        );

        sendParticles(
                level,
                ParticleTypes.END_ROD,
                center,
                70,
                4.0D,
                3.0D,
                4.0D,
                0.16D
        );

        sendParticles(
                level,
                ParticleTypes.PORTAL,
                center,
                100,
                5.0D,
                4.0D,
                5.0D,
                0.25D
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

    private static <T extends ParticleOptions> void sendParticles(
            ServerLevel level,
            T particle,
            Vec3 position,
            int count,
            double spreadX,
            double spreadY,
            double spreadZ,
            double speed
    ) {

        level.sendParticles(
                particle,
                true,
                true,
                position.x,
                position.y,
                position.z,
                count,
                spreadX,
                spreadY,
                spreadZ,
                speed
        );
    }

    public static boolean isRunning(
            ServerLevel level
    ) {

        return SESSIONS.containsKey(
                level.dimension()
        );
    }

    public static void stop(
            ServerLevel level
    ) {

        ShatterSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session != null) {

            OneBlockPlus.LOGGER.info(
                    "Fast world shattering stopped. Cleared chunks: {}.",
                    session.clearedChunks
            );
        }
    }
}