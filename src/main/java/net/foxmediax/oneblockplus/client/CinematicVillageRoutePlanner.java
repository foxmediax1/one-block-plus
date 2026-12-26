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
     * Она не меняется.
     */
    private static final Vec3 LAST_BLOCK =
            new Vec3(64.5D, 180.5D, 0.5D);

    /*
     * Новая позиция камеры приблизительно в 1,5 раза ближе.
     */
    private static final Vec3 LAST_BLOCK_CAMERA =
            new Vec3(56.5D, 177.5D, -12.0D);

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
     * 7380 тиков = 6 минут 9 секунд.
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

        /*
         * Отдельно определяем поверхность непосредственно
         * под местом появления бедрокового массива.
         *
         * Его координаты не зависят от центра домов.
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
         *
         * Цель перенесена к новому навесу с ульями.
         */
        Vec3 beeTarget =
                new Vec3(
                        0.0D,
                        groundY + 5.0D,
                        24.0D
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
                        -24.0D,
                        groundY + 17.0D,
                        38.0D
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
         * 01:34–02:04
         * ЗАКАТ И ПЕРЕХОД В НОЧЬ
         *
         * Время сцены сокращено с 60 до 30 секунд.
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
                40,
                560
        );

        /*
         * --------------------------------------------------
         * 02:04–02:23
         * ПЛАВНОЕ ЗАТЕМНЕНИЕ И ЧЁРНЫЙ ЭКРАН
         * --------------------------------------------------
         */

        addShot(
                frames,
                sunsetPosition,
                villageCenter,
                20,
                360
        );

        /*
         * --------------------------------------------------
         * 02:23–02:33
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
         * 02:33–02:43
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
         * 02:43–03:03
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
         * 03:03–03:23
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
         * 03:23–03:31
         * ПАДЕНИЕ БЕДРОКОВОГО МАССИВА
         * --------------------------------------------------
         *
         * Камера находится дальше от массива,
         * чтобы показать всю его форму и траекторию падения.
         *
         * Цель — фактический центр бедрока,
         * а не центр деревни.
         *
         * 40 тиков перемещение + 120 тиков удержания
         * = 160 тиков, или 8 секунд.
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
         * --------------------------------------------------
         * 03:31–03:38
         * УДАР БЕДРОКА И РАСПРОСТРАНЕНИЕ ЭНЕРГИИ
         * --------------------------------------------------
         *
         * Камера перемещается на противоположную сторону
         * и показывает область удара, пыль и волну частиц.
         *
         * 40 тиков перемещение + 100 тиков удержания
         * = 140 тиков, или 7 секунд.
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
         * --------------------------------------------------
         * 03:38–03:58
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
         * 03:58–04:18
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
         * 04:18–04:28
         * ПОДЪЁМ И УДАР БЕДРОКОВОГО МАССИВА
         * --------------------------------------------------
         *
         * Камера наблюдает за массивом сбоку и сверху.
         * Это позволяет увидеть подъём, вращение и удар.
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
         * --------------------------------------------------
         * 04:28–04:38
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
         * 04:38–04:46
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
         * 04:46–05:47
         * КАМЕРА ПЕРЕМЕЩАЕТСЯ К ОДИНОЧНОМУ БЛОКУ
         *
         * Первые 2 секунды — перемещение.
         * Остаток времени камера неподвижна.
         *
         * Камера расположена ближе к блоку.
         * --------------------------------------------------
         */

        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                40,
                580
        );

        /*
         * --------------------------------------------------
         * 05:47–05:57
         * ПОЯВЛЕНИЕ ОДИНОЧНОГО БЛОКА
         * --------------------------------------------------
         */

        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                40,
                160
        );

        /*
         * --------------------------------------------------
         * 05:57–06:01
         * «Хм.... Так то лучше будет!»
         * --------------------------------------------------
         */

        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                0,
                80
        );

        /*
         * --------------------------------------------------
         * 06:01–06:05
         * «Но.... что-то тут не хватает?»
         * --------------------------------------------------
         */

        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                0,
                80
        );

        /*
         * --------------------------------------------------
         * 06:05–06:15
         * ТИШИНА — 10 СЕКУНД
         * --------------------------------------------------
         */

        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                0,
                200
        );

        /*
         * --------------------------------------------------
         * 06:15–06:19
         * «....»
         * --------------------------------------------------
         */

        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                0,
                80
        );

        /*
         * --------------------------------------------------
         * 06:19–06:29
         * ТИШИНА — ЕЩЁ 10 СЕКУНД
         * --------------------------------------------------
         */

        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                0,
                200
        );

        /*
         * --------------------------------------------------
         * 06:29–06:33
         * «Ноч, выпускай!»
         * --------------------------------------------------
         */

        addShot(
                frames,
                LAST_BLOCK_CAMERA,
                LAST_BLOCK,
                0,
                80
        );

        /*
         * --------------------------------------------------
         * 06:33–06:39
         * МОЛНИЯ И БЕЛАЯ ВСПЫШКА — 6 СЕКУНД
         * --------------------------------------------------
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