package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.resources.ResourceKey;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;

import net.minecraft.world.level.Level;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public final class CinematicUnderworldCleanupManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int RADIUS = 58;

    /*
     * Верхняя часть мира удаляется менеджером разрушения.
     * Здесь удаляется оставшаяся нижняя часть.
     */
    private static final int MIN_Y = -1;
    private static final int MAX_Y = 36;

    private static final int SLICES_PER_TICK = 1;

    private static final Map<
            ResourceKey<Level>,
            CleanupSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicUnderworldCleanupManager() {
    }

    private record ChunkSlice(
            int minX,
            int maxX,
            int minZ,
            int maxZ
    ) {
    }

    private static final class CleanupSession {

        private final ServerLevel level;

        private final List<ChunkSlice> slices;

        private int index;

        private CleanupSession(
                ServerLevel level,
                List<ChunkSlice> slices
        ) {

            this.level = level;
            this.slices = slices;
        }
    }

    public static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicUnderworldCleanupManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic underworld cleanup manager registered."
        );
    }

    public static void start(
            ServerLevel level
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        stop(level);

        int minX =
                CENTER_X - RADIUS;

        int maxX =
                CENTER_X + RADIUS;

        int minZ =
                CENTER_Z - RADIUS;

        int maxZ =
                CENTER_Z + RADIUS;

        List<ChunkSlice> slices =
                createSlices(
                        minX,
                        maxX,
                        minZ,
                        maxZ
                );

        SESSIONS.put(
                level.dimension(),
                new CleanupSession(
                        level,
                        slices
                )
        );

        OneBlockPlus.LOGGER.info(
                "Cinematic lower terrain cleanup started. Slices: {}.",
                slices.size()
        );
    }

    private static List<ChunkSlice> createSlices(
            int minX,
            int maxX,
            int minZ,
            int maxZ
    ) {

        List<ChunkSlice> result =
                new ArrayList<>();

        int minChunkX =
                Math.floorDiv(minX, 16);

        int maxChunkX =
                Math.floorDiv(maxX, 16);

        int minChunkZ =
                Math.floorDiv(minZ, 16);

        int maxChunkZ =
                Math.floorDiv(maxZ, 16);

        for (int chunkX = minChunkX;
             chunkX <= maxChunkX;
             chunkX++) {

            for (int chunkZ = minChunkZ;
                 chunkZ <= maxChunkZ;
                 chunkZ++) {

                int chunkMinX =
                        chunkX * 16;

                int chunkMaxX =
                        chunkMinX + 15;

                int chunkMinZ =
                        chunkZ * 16;

                int chunkMaxZ =
                        chunkMinZ + 15;

                result.add(
                        new ChunkSlice(
                                Math.max(minX, chunkMinX),
                                Math.min(maxX, chunkMaxX),
                                Math.max(minZ, chunkMinZ),
                                Math.min(maxZ, chunkMaxZ)
                        )
                );
            }
        }

        return result;
    }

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

            int end =
                    Math.min(
                            session.index + SLICES_PER_TICK,
                            session.slices.size()
                    );

            for (; session.index < end;
                 session.index++) {

                clearSlice(session);
            }

            if (session.index >= session.slices.size()) {

                OneBlockPlus.LOGGER.info(
                        "Cinematic lower terrain cleanup finished."
                );

                iterator.remove();
            }
        }
    }

    private static void clearSlice(
            CleanupSession session
    ) {

        ChunkSlice slice =
                session.slices.get(
                        session.index
                );

        String command =
                String.format(
                        "fill %d %d %d %d %d %d minecraft:air replace",
                        slice.minX(),
                        MIN_Y,
                        slice.minZ(),
                        slice.maxX(),
                        MAX_Y,
                        slice.maxZ()
                );

        var source =
                session.level.getServer()
                        .createCommandSourceStack()
                        .withLevel(session.level)
                        .withPermission(
                                PermissionSet.ALL_PERMISSIONS
                        );

        session.level.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        command
                );
    }

    public static void stop(
            ServerLevel level
    ) {

        SESSIONS.remove(
                level.dimension()
        );
    }
}