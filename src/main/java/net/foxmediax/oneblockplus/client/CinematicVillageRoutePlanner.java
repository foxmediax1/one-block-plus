package net.foxmediax.oneblockplus.client;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.List;

public final class CinematicVillageRoutePlanner {

    private static final int ANCHOR_X = -18;
    private static final int ANCHOR_Z = 0;

    private static final int SCAN_RADIUS = 60;

    private static final double MIN_CAMERA_RADIUS = 44.0D;
    private static final double MAX_CAMERA_RADIUS = 60.0D;

    private static final int CAMERA_CLEARANCE = 25;
    private static final int WIDE_CAMERA_CLEARANCE = 38;

    private static final Vec3 LAST_BLOCK =
            new Vec3(64.5D, 180.5D, 0.5D);

    private CinematicVillageRoutePlanner() {
    }

    private record VillageBounds(
            int minX,
            int maxX,
            int minZ,
            int maxZ,
            int maxPlankY
    ) {
        double centerX() {
            return (minX + maxX) / 2.0D;
        }

        double centerZ() {
            return (minZ + maxZ) / 2.0D;
        }

        double halfWidth() {
            return (maxX - minX) / 2.0D;
        }

        double halfDepth() {
            return (maxZ - minZ) / 2.0D;
        }
    }

    /**
     * Строит маршрут на основе фактических построек деревни.
     */
    public static List<CinematicCameraController.Keyframe> adapt(
            ServerLevel level,
            List<CinematicCameraController.Keyframe> originalPath
    ) {

        if (!level.dimension().equals(
                net.foxmediax.oneblockplus.core.CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.error(
                    "Cannot calculate cinematic route outside cinematic_world."
            );

            return CinematicVillageRoute.createFixedIntro();
        }

        VillageBounds bounds =
                scanVillage(level);

        if (bounds == null) {

            OneBlockPlus.LOGGER.warn(
                    "Could not detect village buildings. Using fallback bounds."
            );

            int groundY =
                    getSurfaceY(level, ANCHOR_X, ANCHOR_Z);

            bounds = new VillageBounds(
                    ANCHOR_X - 22,
                    ANCHOR_X + 22,
                    ANCHOR_Z - 22,
                    ANCHOR_Z + 22,
                    groundY + 8
            );
        }

        double centerX =
                bounds.centerX();

        double centerZ =
                bounds.centerZ();

        int groundY =
                estimateGroundY(
                        level,
                        centerX,
                        centerZ
                );

        int roofY =
                bounds.maxPlankY();

        double radius =
                Math.clamp(
                        Math.max(
                                bounds.halfWidth(),
                                bounds.halfDepth()
                        ) + 24.0D,
                        MIN_CAMERA_RADIUS,
                        MAX_CAMERA_RADIUS
                );

        Vec3 center =
                new Vec3(
                        centerX,
                        groundY + 4.0D,
                        centerZ
                );

        /*
         * Точки для осмотра отдельных частей деревни.
         */
        Vec3 northWest =
                targetAt(
                        bounds,
                        0.25D,
                        0.25D,
                        groundY
                );

        Vec3 southWest =
                targetAt(
                        bounds,
                        0.25D,
                        0.75D,
                        groundY
                );

        Vec3 northEast =
                targetAt(
                        bounds,
                        0.75D,
                        0.25D,
                        groundY
                );

        Vec3 southEast =
                targetAt(
                        bounds,
                        0.75D,
                        0.75D,
                        groundY
                );

        int wideHeight =
                roofY + WIDE_CAMERA_CLEARANCE;

        int closeHeight =
                roofY + CAMERA_CLEARANCE;

        /*
         * Сохраняем продолжительность исходных сегментов.
         *
         * Поэтому существующая временная шкала сцены
         * остаётся прежней.
         */
        return List.of(

                // 1. Общий обзор с северной стороны.
                frame(
                        level,
                        centerX,
                        centerZ,
                        radius,
                        0.0D,
                        -1.0D,
                        center,
                        wideHeight,
                        0
                ),

                // 2. Западная часть деревни.
                frame(
                        level,
                        centerX,
                        centerZ,
                        radius,
                        -1.0D,
                        -0.4D,
                        northWest,
                        closeHeight,
                        180
                ),

                // 3. Юго-западная часть.
                frame(
                        level,
                        centerX,
                        centerZ,
                        radius,
                        -1.0D,
                        0.45D,
                        southWest,
                        closeHeight,
                        160
                ),

                // 4. Южная часть.
                frame(
                        level,
                        centerX,
                        centerZ,
                        radius,
                        0.0D,
                        1.0D,
                        southWest,
                        closeHeight,
                        160
                ),

                // 5. Юго-восточная часть.
                frame(
                        level,
                        centerX,
                        centerZ,
                        radius,
                        1.0D,
                        0.45D,
                        southEast,
                        closeHeight,
                        160
                ),

                // 6. Северо-восточная часть.
                frame(
                        level,
                        centerX,
                        centerZ,
                        radius,
                        1.0D,
                        -0.45D,
                        northEast,
                        closeHeight,
                        200
                ),

                // 7. Переход к общей панораме.
                frame(
                        level,
                        centerX,
                        centerZ,
                        radius,
                        1.0D,
                        -0.7D,
                        center,
                        wideHeight,
                        1
                ),

                // 8. Удержание общего плана.
                frame(
                        level,
                        centerX,
                        centerZ,
                        radius,
                        1.0D,
                        -0.7D,
                        center,
                        wideHeight,
                        290
                ),

                // 9. Первый участок деревни.
                frame(
                        level,
                        centerX,
                        centerZ,
                        radius,
                        1.0D,
                        -0.3D,
                        northWest,
                        closeHeight,
                        100
                ),

                // 10. Второй участок.
                frame(
                        level,
                        centerX,
                        centerZ,
                        radius,
                        1.0D,
                        0.1D,
                        northEast,
                        closeHeight,
                        90
                ),

                // 11. Третий участок.
                frame(
                        level,
                        centerX,
                        centerZ,
                        radius,
                        1.0D,
                        0.55D,
                        southEast,
                        closeHeight,
                        90
                ),

                // 12. Возвращение к общей панораме.
                frame(
                        level,
                        centerX,
                        centerZ,
                        radius,
                        1.0D,
                        -0.7D,
                        center,
                        wideHeight,
                        100
                ),

                // 13. Переход к последнему блоку.
                new CinematicCameraController.Keyframe(
                        new Vec3(
                                64.5D,
                                148.0D,
                                -48.0D
                        ),
                        LAST_BLOCK,
                        220
                ),

                // 14. Приближение к последнему блоку.
                new CinematicCameraController.Keyframe(
                        new Vec3(
                                52.0D,
                                176.0D,
                                -18.0D
                        ),
                        LAST_BLOCK,
                        120
                ),

                // 15. Удержание финального кадра.
                new CinematicCameraController.Keyframe(
                        new Vec3(
                                52.0D,
                                176.0D,
                                -18.0D
                        ),
                        LAST_BLOCK,
                        80
                )
        );
    }

    /**
     * Ищет деревянные блоки построек в окрестности деревни.
     *
     * Естественные деревья не учитываются,
     * поскольку проверяются именно доски.
     */
    private static VillageBounds scanVillage(
            ServerLevel level
    ) {

        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;

        int minZ = Integer.MAX_VALUE;
        int maxZ = Integer.MIN_VALUE;

        int maxY = Integer.MIN_VALUE;

        int scannedColumns = 0;

        for (int x = ANCHOR_X - SCAN_RADIUS;
             x <= ANCHOR_X + SCAN_RADIUS;
             x++) {

            for (int z = ANCHOR_Z - SCAN_RADIUS;
                 z <= ANCHOR_Z + SCAN_RADIUS;
                 z++) {

                int surfaceY =
                        level.getHeight(
                                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                                x,
                                z
                        );

                int minimumY =
                        Math.max(
                                level.getMinY(),
                                surfaceY - 32
                        );

                boolean found =
                        false;

                for (int y = surfaceY;
                     y >= minimumY;
                     y--) {

                    BlockPos position =
                            new BlockPos(x, y, z);

                    if (!level.getBlockState(position)
                            .is(BlockTags.PLANKS)) {

                        continue;
                    }

                    found = true;

                    maxY = Math.max(
                            maxY,
                            y
                    );

                    break;
                }

                if (!found) {
                    continue;
                }

                scannedColumns++;

                minX = Math.min(minX, x);
                maxX = Math.max(maxX, x);

                minZ = Math.min(minZ, z);
                maxZ = Math.max(maxZ, z);
            }
        }

        if (scannedColumns == 0) {
            return null;
        }

        OneBlockPlus.LOGGER.info(
                "Detected cinematic village bounds: X[{}, {}], Z[{}, {}], maxY={}, columns={}.",
                minX,
                maxX,
                minZ,
                maxZ,
                maxY,
                scannedColumns
        );

        return new VillageBounds(
                minX,
                maxX,
                minZ,
                maxZ,
                maxY
        );
    }

    /**
     * Приблизительно определяет высоту земли.
     *
     * Используется медиана нескольких точек,
     * чтобы крыша отдельного дома не искажала результат.
     */
    private static int estimateGroundY(
            ServerLevel level,
            double centerX,
            double centerZ
    ) {

        int[] heights = new int[9];

        int index = 0;

        for (int offsetX = -8;
             offsetX <= 8;
             offsetX += 8) {

            for (int offsetZ = -8;
                 offsetZ <= 8;
                 offsetZ += 8) {

                heights[index++] =
                        getSurfaceY(
                                level,
                                (int) Math.floor(centerX + offsetX),
                                (int) Math.floor(centerZ + offsetZ)
                        );
            }
        }

        java.util.Arrays.sort(heights);

        return heights[4];
    }

    /**
     * Возвращает безопасную позицию камеры.
     */
    private static CinematicCameraController.Keyframe frame(
            ServerLevel level,
            double centerX,
            double centerZ,
            double radius,
            double directionX,
            double directionZ,
            Vec3 lookAt,
            double minimumY,
            int duration
    ) {

        double length =
                Math.sqrt(
                        directionX * directionX
                                + directionZ * directionZ
                );

        directionX /= length;
        directionZ /= length;

        double x =
                centerX + directionX * radius;

        double z =
                centerZ + directionZ * radius;

        int surfaceY =
                getSurfaceY(
                        level,
                        (int) Math.floor(x),
                        (int) Math.floor(z)
                );

        double y =
                Math.max(
                        surfaceY + CAMERA_CLEARANCE,
                        minimumY
                );

        return new CinematicCameraController.Keyframe(
                new Vec3(x, y, z),
                lookAt,
                duration
        );
    }

    /**
     * Создаёт целевую точку внутри границ поселения.
     */
    private static Vec3 targetAt(
            VillageBounds bounds,
            double fractionX,
            double fractionZ,
            int groundY
    ) {

        double x =
                bounds.minX()
                        + (bounds.maxX() - bounds.minX())
                        * fractionX;

        double z =
                bounds.minZ()
                        + (bounds.maxZ() - bounds.minZ())
                        * fractionZ;

        return new Vec3(
                x,
                groundY + 4.0D,
                z
        );
    }

    private static int getSurfaceY(
            ServerLevel level,
            int x,
            int z
    ) {

        return Math.max(
                level.getMinY() + 1,
                level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        x,
                        z
                )
        );
    }
}