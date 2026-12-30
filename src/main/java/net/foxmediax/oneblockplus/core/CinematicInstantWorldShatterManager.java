package net.foxmediax.oneblockplus.core;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.Level;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CinematicInstantWorldShatterManager {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int MIN_CHUNK_X = -33;
    private static final int MAX_CHUNK_X = 30;

    private static final int MIN_CHUNK_Z = -31;
    private static final int MAX_CHUNK_Z = 32;

    private static final int KEEP_RADIUS = 8;

    private static final int SLICE_HEIGHT = 63;

    private static final int KEEP_MIN_X =
            CENTER_X - KEEP_RADIUS;

    private static final int KEEP_MAX_X =
            CENTER_X + KEEP_RADIUS;

    private static final int KEEP_MIN_Z =
            CENTER_Z - KEEP_RADIUS;

    private static final int KEEP_MAX_Z =
            CENTER_Z + KEEP_RADIUS;

    private static final int MIN_X =
            MIN_CHUNK_X * 16;

    private static final int MAX_X =
            MAX_CHUNK_X * 16 + 15;

    private static final int MIN_Z =
            MIN_CHUNK_Z * 16;

    private static final int MAX_Z =
            MAX_CHUNK_Z * 16 + 15;

    private CinematicInstantWorldShatterManager() {
    }

    private record ClearRectangle(
            int minX,
            int minZ,
            int maxX,
            int maxZ
    ) {
    }

    /*
     * ==============================================
     * ГЛАВНЫЙ ЗАПУСК
     * ==============================================
     */

    public static void destroy(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "Instant world shatter cancelled: wrong dimension."
            );

            return;
        }

        long startTime =
                System.nanoTime();

        int scannedChunks = 0;
        int clearedChunks = 0;
        int skippedChunks = 0;
        int fillCommands = 0;

        int minY =
                level.getMinY();

        /*
         * Обрабатываем все чанки области.
         * Незагруженные чанки не генерируем.
         */
        for (int chunkX = MIN_CHUNK_X;
             chunkX <= MAX_CHUNK_X;
             chunkX++) {

            for (int chunkZ = MIN_CHUNK_Z;
                 chunkZ <= MAX_CHUNK_Z;
                 chunkZ++) {

                scannedChunks++;

                if (!level.hasChunk(chunkX, chunkZ)) {

                    skippedChunks++;

                    continue;
                }

                /*
                 * Берём сохранённые исходные высоты.
                 */
                CinematicWorldSurfaceCache.captureChunk(
                        level,
                        chunkX,
                        chunkZ
                );

                int highestSurfaceY =
                        findHighestOriginalBlock(
                                level,
                                chunkX,
                                chunkZ
                        );

                int maxY =
                        Math.min(
                                level.getMaxY() - 1,
                                highestSurfaceY - 1
                        );

                if (maxY < minY) {

                    clearedChunks++;

                    continue;
                }

                int chunkMinX =
                        chunkX * 16;

                int chunkMinZ =
                        chunkZ * 16;

                List<ClearRectangle> rectangles =
                        createClearRectangles(
                                chunkMinX,
                                chunkMinZ
                        );

                /*
                 * Каждый вертикальный слой очищается сразу.
                 */
                for (int sliceMinY = minY;
                     sliceMinY <= maxY;
                     sliceMinY += SLICE_HEIGHT) {

                    int sliceMaxY =
                            Math.min(
                                    maxY,
                                    sliceMinY + SLICE_HEIGHT - 1
                            );

                    for (ClearRectangle rectangle : rectangles) {

                        executeFill(
                                level,
                                rectangle,
                                sliceMinY,
                                sliceMaxY
                        );

                        fillCommands++;
                    }
                }

                clearedChunks++;
            }
        }

        /*
         * Удаляем всех временных существ в области.
         * Игроки и BlockDisplay камеры сохраняются.
         */
        removeTemporaryEntities(level);

        /*
         * На центральной площадке освобождаем пространство
         * над маяком, чтобы его луч ничто не перекрывало.
         */
        CinematicSurfaceBeaconManager.clearSkyAbove(level);

        long durationMillis =
                (System.nanoTime() - startTime) / 1_000_000L;

        OneBlockPlus.LOGGER.info(
                "Instant cinematic world destruction completed. Scanned: {}, cleared: {}, skipped: {}, fill commands: {}, duration: {} ms.",
                scannedChunks,
                clearedChunks,
                skippedChunks,
                fillCommands,
                durationMillis
        );
    }

    /*
     * ==============================================
     * ПОИСК ИСХОДНОЙ ВЫСОТЫ ЧАНКА
     * ==============================================
     */

    private static int findHighestOriginalBlock(
            ServerLevel level,
            int chunkX,
            int chunkZ
    ) {

        int highest =
                level.getMinY();

        int minX =
                chunkX * 16;

        int minZ =
                chunkZ * 16;

        for (int x = minX; x < minX + 16; x++) {

            for (int z = minZ; z < minZ + 16; z++) {

                highest = Math.max(
                        highest,
                        CinematicWorldSurfaceCache.getHighestBlockY(
                                level,
                                x,
                                z
                        )
                );
            }
        }

        return highest;
    }

    /*
     * ==============================================
     * СОЗДАНИЕ ОБЛАСТЕЙ ОЧИСТКИ
     * ==============================================
     */

    /**
     * Делит область чанка на прямоугольники,
     * исключая площадку под маяком.
     */
    private static List<ClearRectangle> createClearRectangles(
            int chunkMinX,
            int chunkMinZ
    ) {

        int chunkMaxX =
                chunkMinX + 15;

        int chunkMaxZ =
                chunkMinZ + 15;

        int intersectionMinX =
                Math.max(chunkMinX, KEEP_MIN_X);

        int intersectionMaxX =
                Math.min(chunkMaxX, KEEP_MAX_X);

        int intersectionMinZ =
                Math.max(chunkMinZ, KEEP_MIN_Z);

        int intersectionMaxZ =
                Math.min(chunkMaxZ, KEEP_MAX_Z);

        /*
         * Чанк не пересекается с платформой:
         * очищаем его целиком.
         */
        if (intersectionMinX > intersectionMaxX
                || intersectionMinZ > intersectionMaxZ) {

            return List.of(
                    new ClearRectangle(
                            chunkMinX,
                            chunkMinZ,
                            chunkMaxX,
                            chunkMaxZ
                    )
            );
        }

        List<ClearRectangle> rectangles =
                new ArrayList<>(4);

        /*
         * Полоса перед защищённой областью.
         */
        if (chunkMinZ < intersectionMinZ) {

            rectangles.add(
                    new ClearRectangle(
                            chunkMinX,
                            chunkMinZ,
                            chunkMaxX,
                            intersectionMinZ - 1
                    )
            );
        }

        /*
         * Полоса за защищённой областью.
         */
        if (intersectionMaxZ < chunkMaxZ) {

            rectangles.add(
                    new ClearRectangle(
                            chunkMinX,
                            intersectionMaxZ + 1,
                            chunkMaxX,
                            chunkMaxZ
                    )
            );
        }

        /*
         * Левая часть между верхней и нижней полосами.
         */
        if (chunkMinX < intersectionMinX) {

            rectangles.add(
                    new ClearRectangle(
                            chunkMinX,
                            intersectionMinZ,
                            intersectionMinX - 1,
                            intersectionMaxZ
                    )
            );
        }

        /*
         * Правая часть между верхней и нижней полосами.
         */
        if (intersectionMaxX < chunkMaxX) {

            rectangles.add(
                    new ClearRectangle(
                            intersectionMaxX + 1,
                            intersectionMinZ,
                            chunkMaxX,
                            intersectionMaxZ
                    )
            );
        }

        return rectangles;
    }

    /*
     * ==============================================
     * ВЫПОЛНЕНИЕ КОМАНДЫ FILL
     * ==============================================
     */

    private static void executeFill(
            ServerLevel level,
            ClearRectangle rectangle,
            int minY,
            int maxY
    ) {

        String command =
                String.format(
                        Locale.ROOT,
                        "fill %d %d %d %d %d %d minecraft:air replace",
                        rectangle.minX(),
                        minY,
                        rectangle.minZ(),
                        rectangle.maxX(),
                        maxY,
                        rectangle.maxZ()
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

    /*
     * ==============================================
     * УДАЛЕНИЕ СУЩЕСТВ
     * ==============================================
     */

    private static void removeTemporaryEntities(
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
}