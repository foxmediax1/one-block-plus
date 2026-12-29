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

    /*
     * Координата одиночного блока.
     */
    private static final Vec3 LAST_BLOCK =
            new Vec3(64.5D, 180.5D, 0.5D);

    /*
     * Камера находится приблизительно в 7,7 блока
     * от центра анимированного блока.
     */
    private static final Vec3 LAST_BLOCK_CAMERA =
            new Vec3(60.5D, 182.0D, -6.0D);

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
     * Общая длительность:
     * 7380 тиков = 6 минут 9 секунд.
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

        /*
         * Определяем поверхность непосредственно
         * под местом появления бедрокового массива.
         */
        int bedrockGroundY =
                getSurfaceY(
                        level,
                        ANCHOR_X,
                        ANCHOR_Z
                ) - 1;

        Vec3 villageCenter =
                new Vec3(
                        centerX,
                        groundY + 5.0D,
                        centerZ
                );

        Vec3 roadTarget =
                new Vec3(
                        -14.0D,
                        groundY + 2.0D,
                        3.0D
                );

        Vec3 farmTarget =
                new Vec3(
                        0.0D,
                        groundY + 2.0D,
                        -12.0D
                );

        /*
         * Камера направлена на обновлённую пасеку.
         */
        Vec3 beeTarget =
                new Vec3(
                        0.0D,
                        groundY + 5.0D,
                        24.0D
                );

        Vec3 houseTarget =
                targetAt(
                        bounds,
                        0.25D,
                        0.35D,
                        groundY
                );

        Vec3 sunsetPosition =
                new Vec3(
                        centerX + 88.0D,
                        groundY + 68.0D,
                        centerZ + 42.0D
                );

        List<CinematicCameraController.Keyframe> frames =
                new ArrayList<>();

        /*
         * 00:00–00:08
         * Общий план деревни.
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
                160
        );

        /*
         * 00:08–00:18
         * Дорожки и жители.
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
                160
        );

        /*
         * 00:18–00:30
         * Ферма и фермер.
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
                200
        );

        /*
         * 00:30–00:48
         * Пасека и пчёлы.
         */
        addShot(
                frames,
                new Vec3(
                        -24.0D,
                        groundY + 17.0D,
                        38.0D
                ),
                beeTarget,
                60,
                300
        );

        /*
         * 00:48–00:56
         * Приближённый вид деревни.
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
                100
        );

        /*
         * 00:56–01:06
         * Отдаление от деревни.
         * Камера готовится показать закат.
         */
        addShot(
                frames,
                new Vec3(
                        centerX + 58.0D,
                        groundY + 55.0D,
                        centerZ + 60.0D
                ),
                villageCenter,
                200,
                0
        );

        /*
         * 01:06–01:36
         * Закат.
         */
        addShot(
                frames,
                sunsetPosition,
                villageCenter,
                40,
                560
        );

        /*
         * 01:36–01:55
         * Затемнение перед катастрофой.
         */
        addShot(
                frames,
                sunsetPosition,
                villageCenter,
                20,
                360
        );

        /*
         * 01:55–02:05
         * Жители начинают убегать.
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
         * 02:05–02:15
         * Метеоритный дождь.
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
         * 02:15–02:35
         * Эндермены разрушают дома.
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
         * 02:35–02:55
         * Общая панорама разрушающейся деревни.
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
         * 02:55–03:03
         * Падение бедрокового массива.
         *
         * Камера смотрит непосредственно на место
         * появления массива в точке (-18, 0).
         */
        addShot(
                frames,
                new Vec3(
                        ANCHOR_X - 34.0D,
                        bedrockGroundY + 24.0D,
                        ANCHOR_Z - 42.0D
                ),
                new Vec3(
                        ANCHOR_X + 0.5D,
                        bedrockGroundY + 28.0D,
                        ANCHOR_Z + 0.5D
                ),
                40,
                120
        );

        /*
         * 03:03–03:10
         * Первый удар и энергетический след.
         */
        addShot(
                frames,
                new Vec3(
                        ANCHOR_X + 34.0D,
                        bedrockGroundY + 20.0D,
                        ANCHOR_Z - 36.0D
                ),
                new Vec3(
                        ANCHOR_X + 0.5D,
                        bedrockGroundY + 3.0D,
                        ANCHOR_Z + 0.5D
                ),
                40,
                100
        );

        /*
         * 03:10–03:30
         * Подготовка бедрокового массива
         * к повторному удару.
         *
         * Это не кадр заражения: сама волна ещё
         * не должна отображаться до второго удара.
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
         * 03:30–03:50
         * Второй обзор перед ударом.
         * Камера продолжает следить за бедроком.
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
         * 03:50–04:00
         * Подъём и повторный удар бедрокового массива.
         */
        addShot(
                frames,
                new Vec3(
                        centerX + 28.0D,
                        groundY + 22.0D,
                        centerZ - 30.0D
                ),
                new Vec3(
                        centerX,
                        groundY + 8.0D,
                        centerZ
                ),
                40,
                160
        );

        /*
         * 04:00–04:10
         * Разлёт блоков и исчезновение мира.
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
         * 04:10–04:30
         * Бедроковая волна после разрушения.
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
         * 04:30–04:50
         * Распространение скалка после бедрока.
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
         * 04:50–04:58
         * Переход в пустоту.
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
         * 04:58–05:29
         * Камера перемещается к одиночному блоку.
         *
         * Первые 2 секунды — перемещение.
         * Затем камера удерживает крупный план.
         */
        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                40,
                580
        );

        /*
         * 05:29–05:39
         * Появление одиночного блока.
         */
        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                40,
                160
        );

        /*
         * 05:39–05:43
         * «Хм.... Так то лучше будет!»
         */
        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                0,
                80
        );

        /*
         * 05:43–05:47
         * «Но.... что-то тут не хватает?»
         */
        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                0,
                80
        );

        /*
         * 05:47–05:51
         * Тишина.
         */
        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                0,
                80
        );

        /*
         * 05:51–05:55
         * «....»
         */
        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                0,
                80
        );

        /*
         * 05:55–05:59
         * Ещё одна пауза.
         */
        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                0,
                80
        );

        /*
         * 05:59–06:03
         * «Ноч, выпускай!»
         */
        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                0,
                80
        );

        /*
         * 06:03–06:09
         * Молния и белая вспышка.
         */
        addShot(
                frames,
                LAST_BLOCK_CAMERA,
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

        if (totalDuration != 7380) {

            OneBlockPlus.LOGGER.warn(
                    "Cinematic route duration differs from the expected 7380 ticks: {}.",
                    totalDuration
            );
        }

        return List.copyOf(frames);
    }

    /**
     * Добавляет один кадр и время удержания.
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