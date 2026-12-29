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

public final class CinematicVoidFloorManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int MIN_CHUNK_X = -33;
    private static final int MAX_CHUNK_X = 30;

    private static final int MIN_CHUNK_Z = -31;
    private static final int MAX_CHUNK_Z = 32;

    private static final int SCAN_BUDGET_PER_TICK = 256;

    private static final int CHUNKS_PER_TICK = 1;

    private static final Map<
            ResourceKey<Level>,
            FloorSession
            > SESSIONS = new HashMap<>();

    private static final List<ChunkCoordinate> ORDERED_CHUNKS =
            createChunkOrder();

    private static boolean registered;

    private CinematicVoidFloorManager() {
    }

    private record ChunkCoordinate(
            int x,
            int z
    ) {
    }

    private static final class FloorSession {

        private final ServerLevel level;

        private int chunkIndex;

        private int scannedChunks;

        private int clearedChunks;

        private int skippedChunks;

        private FloorSession(ServerLevel level) {
            this.level = level;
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
                CinematicVoidFloorManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic void floor manager registered."
        );
    }

    /**
     * Запускает удаление нижнего слоя мира.
     */
    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        register();

        if (SESSIONS.containsKey(level.dimension())) {
            return;
        }

        SESSIONS.put(
                level.dimension(),
                new FloorSession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic void floor removal started. Area: 64 x 64 chunks."
        );
    }

    private static void tick(MinecraftServer server) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                FloorSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            FloorSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                iterator.remove();

                continue;
            }

            processSession(session);

            if (session.chunkIndex >= ORDERED_CHUNKS.size()) {

                OneBlockPlus.LOGGER.info(
                        "Cinematic void floor removal completed. Cleared chunks: {}, skipped chunks: {}, scanned chunks: {}.",
                        session.clearedChunks,
                        session.skippedChunks,
                        session.scannedChunks
                );

                iterator.remove();
            }
        }
    }

    /**
     * Обрабатывает загруженные чанки.
     *
     * Незагруженные чанки не генерируются.
     */
    private static void processSession(
            FloorSession session
    ) {

        int scannedThisTick = 0;

        int clearedThisTick = 0;

        while (session.chunkIndex < ORDERED_CHUNKS.size()
                && scannedThisTick < SCAN_BUDGET_PER_TICK
                && clearedThisTick < CHUNKS_PER_TICK) {

            ChunkCoordinate chunk =
                    ORDERED_CHUNKS.get(
                            session.chunkIndex++
                    );

            session.scannedChunks++;

            scannedThisTick++;

            if (!session.level.hasChunk(
                    chunk.x(),
                    chunk.z()
            )) {

                session.skippedChunks++;

                continue;
            }

            clearChunkFloor(
                    session.level,
                    chunk
            );

            session.clearedChunks++;

            clearedThisTick++;
        }
    }

    /**
     * Удаляет блоки на минимальной высоте мира.
     */
    private static void clearChunkFloor(
            ServerLevel level,
            ChunkCoordinate chunk
    ) {

        int minX =
                chunk.x() * 16;

        int minZ =
                chunk.z() * 16;

        int minY =
                level.getMinY();

        String command =
                String.format(
                        Locale.ROOT,
                        "fill %d %d %d %d %d %d minecraft:air replace",
                        minX,
                        minY,
                        minZ,
                        minX + 15,
                        minY,
                        minZ + 15
                );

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

        return SESSIONS.containsKey(
                level.dimension()
        );
    }

    public static void stop(ServerLevel level) {

        FloorSession removed =
                SESSIONS.remove(
                        level.dimension()
                );

        if (removed != null) {

            OneBlockPlus.LOGGER.info(
                    "Cinematic void floor removal stopped."
            );
        }
    }
}