package net.foxmediax.oneblockplus.client;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class CinematicVillageRoutePlanner {

    private static final int ANCHOR_X = -18;
    private static final int ANCHOR_Z = 0;

    private static final int SCAN_RADIUS = 60;

    private static final int CAMERA_CLEARANCE = 12;
    private static final int WIDE_CAMERA_CLEARANCE = 48;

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
    }

    /**
     * Создаёт полный маршрут вступительной сцены.
     *
     * Общая длительность маршрута:
     * 8580 тиков = 7 минут 9 секунд.
     *
     * Длительность сегмента задаётся в Keyframe,
     * который является конечной точкой сегмента.
     */
    public static List<CinematicCameraController.Keyframe> adapt(
            ServerLevel level,
            List<CinematicCameraController.Keyframe> originalPath
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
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
                    getSurfaceY(
                            level,
                            ANCHOR_X,
                            ANCHOR_Z
                    );

            bounds = new VillageBounds(
                    ANCHOR_X - 28,
                    ANCHOR_X + 28,
                    ANCHOR_Z - 28,
                    ANCHOR_Z + 28,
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
                Math.max(
                        bounds.maxPlankY(),
                        groundY + 8
                );

        Vec3 villageCenter =
                new Vec3(
                        centerX,
                        groundY + 5.0D,
                        centerZ
                );

        /*
         * Дорожки возле центральной части деревни.
         */
        Vec3 roadTarget =
                new Vec3(
                        -14.0D,
                        groundY + 2.0D,
                        3.0D
                );

        /*
         * Грядка и фермерское поле.
         */
        Vec3 farmTarget =
                new Vec3(
                        0.0D,
                        groundY + 2.0D,
                        -12.0D
                );

        /*
         * Пасека и пчёлы.
         */
        Vec3 beeTarget =
                new Vec3(
                        -7.0D,
                        groundY + 4.0D,
                        20.0D
                );

        /*
         * Реальный дом выбирается по расположению
         * деревянных блоков уже построенной деревни.
         */
        Vec3 houseTarget =
                targetAt(
                        bounds,
                        0.25D,
                        0.35D,
                        groundY
                );

        List<CinematicCameraController.Keyframe> frames =
                new ArrayList<>();

        /*
         * --------------------------------------------------
         * 00:00–00:12
         * ОБЩИЙ ПЛАН ДЕРЕВНИ
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX + 0.5D,
                        Math.max(
                                roofY + WIDE_CAMERA_CLEARANCE,
                                groundY + 48.0D
                        ),
                        centerZ - 70.0D
                ),
                villageCenter,
                0,
                240
        );

        /*
         * --------------------------------------------------
         * 00:12–00:24
         * ДОРОЖКИ И ПРОГУЛИВАЮЩИЕСЯ ЖИТЕЛИ
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX - 34.0D,
                        groundY + CAMERA_CLEARANCE,
                        centerZ - 18.0D
                ),
                roadTarget,
                40,
                200
        );

        /*
         * --------------------------------------------------
         * 00:24–00:39
         * ФЕРМА И ФЕРМЕР
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        15.0D,
                        groundY + 13.0D,
                        -15.0D
                ),
                farmTarget,
                40,
                260
        );

        /*
         * --------------------------------------------------
         * 00:39–01:09
         * ПАСЕКА И ПЧЁЛЫ
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        -25.0D,
                        groundY + 15.0D,
                        27.0D
                ),
                beeTarget,
                60,
                540
        );

        /*
         * --------------------------------------------------
         * 01:09–01:16.5
         * ПРИБЛИЖЁННЫЙ ВИД ДЕРЕВНИ
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX - 42.0D,
                        roofY + 30.0D,
                        centerZ - 30.0D
                ),
                villageCenter,
                60,
                90
        );

        /*
         * --------------------------------------------------
         * 01:16.5–01:34
         * ПЛАВНОЕ ОТДАЛЕНИЕ ОТ ДЕРЕВНИ
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX + 58.0D,
                        groundY + 55.0D,
                        centerZ + 60.0D
                ),
                villageCenter,
                350,
                0
        );

        /*
         * --------------------------------------------------
         * 01:34–02:34
         * ЗАКАТ И ПЕРЕХОД В НОЧЬ
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX + 88.0D,
                        groundY + 68.0D,
                        centerZ + 42.0D
                ),
                villageCenter,
                40,
                1160
        );

        /*
         * --------------------------------------------------
         * 02:34–02:53
         * ПЛАВНОЕ ЗАТЕМНЕНИЕ И ЧЁРНЫЙ ЭКРАН
         * --------------------------------------------------
         */

        Vec3 sunsetPosition =
                new Vec3(
                        centerX + 88.0D,
                        groundY + 68.0D,
                        centerZ + 42.0D
                );

        addShot(
                frames,
                sunsetPosition,
                villageCenter,
                20,
                360
        );

        /*
         * --------------------------------------------------
         * 02:53–03:03
         * ЖИТЕЛИ НАЧИНАЮТ УБЕГАТЬ
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX - 36.0D,
                        groundY + 14.0D,
                        centerZ + 5.0D
                ),
                roadTarget,
                40,
                160
        );

        /*
         * --------------------------------------------------
         * 03:03–03:13
         * МЕТЕОРИТНЫЙ ДОЖДЬ
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX - 8.0D,
                        groundY + 37.0D,
                        centerZ - 34.0D
                ),
                new Vec3(
                        centerX,
                        groundY + 30.0D,
                        centerZ
                ),
                40,
                160
        );

        /*
         * --------------------------------------------------
         * 03:13–03:33
         * ЭНДЕРМЕНЫ РАЗРУШАЮТ ДОМА
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        houseTarget.x - 19.0D,
                        groundY + 17.0D,
                        houseTarget.z - 19.0D
                ),
                houseTarget,
                40,
                360
        );

        /*
         * --------------------------------------------------
         * 03:33–03:53
         * ОБЗОР РАЗРУШАЮЩЕЙСЯ ДЕРЕВНИ
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX + 55.0D,
                        groundY + 42.0D,
                        centerZ + 48.0D
                ),
                villageCenter,
                40,
                360
        );

        /*
         * --------------------------------------------------
         * 03:53–03:59
         * КАМЕРА ПОВОРАЧИВАЕТСЯ К НЕБУ
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX - 10.0D,
                        groundY + 27.0D,
                        centerZ - 30.0D
                ),
                new Vec3(
                        centerX,
                        groundY + 58.0D,
                        centerZ
                ),
                40,
                80
        );

        /*
         * --------------------------------------------------
         * 03:59–04:08
         * ПОЯВЛЕНИЕ И ПАДЕНИЕ БЕДРОКА
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX - 4.0D,
                        groundY + 25.0D,
                        centerZ - 18.0D
                ),
                new Vec3(
                        centerX,
                        groundY + 24.0D,
                        centerZ
                ),
                40,
                140
        );

        /*
         * --------------------------------------------------
         * 04:08–04:28
         * БОКОВОЙ ВИД РАСПРОСТРАНЕНИЯ ЗАРАЖЕНИЯ
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX + 68.0D,
                        groundY + 27.0D,
                        centerZ + 6.0D
                ),
                new Vec3(
                        centerX,
                        groundY + 5.0D,
                        centerZ
                ),
                40,
                360
        );

        /*
         * --------------------------------------------------
         * 04:28–04:48
         * ВОЛНЫ ЗАРАЖЕНИЯ И МОЛНИИ
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX + 55.0D,
                        groundY + 38.0D,
                        centerZ + 36.0D
                ),
                new Vec3(
                        centerX,
                        groundY + 12.0D,
                        centerZ
                ),
                40,
                360
        );

        /*
         * --------------------------------------------------
         * 04:48–04:58
         * ПОДЪЁМ И УДАР БЕДРОКОВОГО МАССИВА
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX + 18.0D,
                        groundY + 46.0D,
                        centerZ - 24.0D
                ),
                new Vec3(
                        centerX,
                        groundY + 10.0D,
                        centerZ
                ),
                40,
                160
        );

        /*
         * --------------------------------------------------
         * 04:58–05:08
         * РАЗЛЁТ БЛОКОВ И ИСЧЕЗНОВЕНИЕ МИРА
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX + 64.0D,
                        groundY + 58.0D,
                        centerZ + 60.0D
                ),
                villageCenter,
                40,
                160
        );

        /*
         * --------------------------------------------------
         * 05:08–05:16
         * ПУСТОТА
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        centerX + 12.0D,
                        groundY + 82.0D,
                        centerZ + 12.0D
                ),
                new Vec3(
                        centerX,
                        groundY + 4.0D,
                        centerZ
                ),
                40,
                120
        );

        /*
         * --------------------------------------------------
         * 05:16–06:17
         * КАМЕРА ПЕРЕМЕЩАЕТСЯ К ОДИНОЧНОМУ БЛОКУ
         *
         * Первые 2 секунды — перемещение.
         * Остаток времени камера неподвижна.
         *
         * Экран в это время затемнён.
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        52.0D,
                        176.0D,
                        -18.0D
                ),
                LAST_BLOCK,
                40,
                1180
        );

        /*
         * --------------------------------------------------
         * 06:17–06:27
         * ПОЯВЛЕНИЕ И ТРЯСКА ОДИНОЧНОГО БЛОКА
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        52.0D,
                        176.0D,
                        -18.0D
                ),
                LAST_BLOCK,
                40,
                160
        );

        /*
         * --------------------------------------------------
         * 06:27–06:31
         * «Хм.... Так то лучше будет!»
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        52.0D,
                        176.0D,
                        -18.0D
                ),
                LAST_BLOCK,
                0,
                80
        );

        /*
         * --------------------------------------------------
         * 06:31–06:35
         * «Но.... что-то тут не хватает?»
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        52.0D,
                        176.0D,
                        -18.0D
                ),
                LAST_BLOCK,
                0,
                80
        );

        /*
         * --------------------------------------------------
         * 06:35–06:45
         * ТИШИНА — 10 СЕКУНД
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        52.0D,
                        176.0D,
                        -18.0D
                ),
                LAST_BLOCK,
                0,
                200
        );

        /*
         * --------------------------------------------------
         * 06:45–06:49
         * «....»
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        52.0D,
                        176.0D,
                        -18.0D
                ),
                LAST_BLOCK,
                0,
                80
        );

        /*
         * --------------------------------------------------
         * 06:49–06:59
         * ТИШИНА — ЕЩЁ 10 СЕКУНД
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        52.0D,
                        176.0D,
                        -18.0D
                ),
                LAST_BLOCK,
                0,
                200
        );

        /*
         * --------------------------------------------------
         * 06:59–07:03
         * «Ноч, выпускай!»
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        52.0D,
                        176.0D,
                        -18.0D
                ),
                LAST_BLOCK,
                0,
                80
        );

        /*
         * --------------------------------------------------
         * 07:03–07:09
         * МОЛНИЯ И БЕЛАЯ ВСПЫШКА — 6 СЕКУНД
         * --------------------------------------------------
         */

        addShot(
                frames,
                new Vec3(
                        52.0D,
                        176.0D,
                        -18.0D
                ),
                LAST_BLOCK,
                0,
                120
        );

        int totalDuration =
                frames.stream()
                        .mapToInt(
                                CinematicCameraController.Keyframe::durationTicks
                        )
                        .sum();

        OneBlockPlus.LOGGER.info(
                "Cinematic story route created. Total duration: {} ticks ({} seconds).",
                totalDuration,
                totalDuration / 20
        );

        return List.copyOf(frames);
    }

    /**
     * Добавляет один кадр и время удержания.
     *
     * moveTicks — продолжительность перемещения
     * от предыдущего кадра до текущего.
     *
     * holdTicks — время удержания текущего ракурса.
     */
    private static void addShot(
            List<CinematicCameraController.Keyframe> frames,
            Vec3 position,
            Vec3 lookAt,
            int moveTicks,
            int holdTicks
    ) {

        if (frames.isEmpty()) {

            frames.add(
                    new CinematicCameraController.Keyframe(
                            position,
                            lookAt,
                            0
                    )
            );

        } else {

            frames.add(
                    new CinematicCameraController.Keyframe(
                            position,
                            lookAt,
                            moveTicks
                    )
            );
        }

        if (holdTicks > 0) {

            frames.add(
                    new CinematicCameraController.Keyframe(
                            position,
                            lookAt,
                            holdTicks
                    )
            );
        }
    }

    /**
     * Ищет деревянные блоки построек деревни.
     *
     * Используются реальные координаты уже построенных домов.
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

                boolean found = false;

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
     * Определяет примерную высоту поверхности.
     *
     * Медиана девяти точек защищает от влияния крыш.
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

        Arrays.sort(heights);

        return heights[4];
    }

    /**
     * Создаёт цель камеры внутри границ поселения.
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
                groundY + 5.0D,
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