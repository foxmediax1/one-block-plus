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
    private static final int WIDE_CAMERA_CLEARANCE = 48;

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
     * Создаёт маршрут первой части сцены в cinematic_world.
     * Его длительность — 6960 тиков: в конце камера смотрит
     * в кратер бездны, засасывается в демонический глаз и
     * удерживается там во время чёрного экрана. Финальная сцена
     * с одиночным блоком обрабатывается отдельным маршрутом
     * контроллера в измерении oneblock_finale.
     */
    public static List<CinematicCameraController.Keyframe> adapt(
            ServerLevel level
    ) {

        if (!level.dimension().equals(CinematicDimensionManager.DIMENSION_KEY)) {
            OneBlockPlus.LOGGER.error(
                    "Cannot calculate cinematic route outside cinematic_world."
            );
            return CinematicVillageRoute.createFixedIntro();
        }

        VillageBounds bounds = scanVillage(level);

        if (bounds == null) {
            OneBlockPlus.LOGGER.warn(
                    "Could not detect village buildings. Using fallback bounds."
            );

            int groundY = getSurfaceY(level, ANCHOR_X, ANCHOR_Z);

            bounds = new VillageBounds(
                    ANCHOR_X - 28,
                    ANCHOR_X + 28,
                    ANCHOR_Z - 28,
                    ANCHOR_Z + 28,
                    groundY + 8
            );
        }

        double centerX = bounds.centerX();
        double centerZ = bounds.centerZ();

        int groundY = estimateGroundY(level, centerX, centerZ);

        int roofY = Math.max(bounds.maxPlankY(), groundY + 8);

        int bedrockGroundY =
                getSurfaceY(level, ANCHOR_X, ANCHOR_Z) - 1;

        Vec3 villageCenter =
                new Vec3(centerX, groundY + 5.0D, centerZ);

        Vec3 roadTarget =
                new Vec3(-14.0D, groundY + 2.0D, 3.0D);

        Vec3 farmTarget =
                new Vec3(0.0D, groundY + 2.0D, -12.0D);

        Vec3 beeTarget =
                new Vec3(0.0D, groundY + 5.0D, 24.0D);

        Vec3 houseA =
                targetAt(bounds, 0.25D, 0.35D, groundY);

        Vec3 houseB =
                targetAt(bounds, 0.65D, 0.30D, groundY);

        Vec3 houseC =
                targetAt(bounds, 0.45D, 0.70D, groundY);

        Vec3 sunsetPosition =
                new Vec3(
                        centerX + 88.0D,
                        groundY + 68.0D,
                        centerZ + 42.0D
                );

        RouteBuilder route = new RouteBuilder();

        /*
         * ==================================================
         * 00:00–00:08 (0–160). Общий план деревни.
         * Камера плавно снижается и приближается.
         * ==================================================
         */
        route.cut(
                new Vec3(
                        centerX + 0.5D,
                        Math.max(roofY + WIDE_CAMERA_CLEARANCE, groundY + 48.0D) + 6.0D,
                        centerZ - 78.0D
                ),
                villageCenter
        );

        route.move(
                new Vec3(
                        centerX + 0.5D,
                        Math.max(roofY + WIDE_CAMERA_CLEARANCE, groundY + 48.0D),
                        centerZ - 64.0D
                ),
                villageCenter,
                160
        );

        /*
         * ==================================================
         * 00:08–00:18 (160–360). Дорожки и жители.
         * Резкая склейка в западную часть деревни,
         * затем скольжение вдоль дороги.
         * ==================================================
         */
        route.cut(
                new Vec3(centerX - 26.0D, groundY + 8.0D, centerZ - 9.0D),
                roadTarget
        );

        route.move(
                new Vec3(centerX - 18.0D, groundY + 7.0D, centerZ - 4.0D),
                roadTarget.add(0.0D, 0.0D, 2.0D),
                200
        );

        /*
         * ==================================================
         * 00:18–00:30 (360–600). Ферма и фермер.
         * ==================================================
         */
        route.cut(
                new Vec3(10.0D, groundY + 9.0D, -16.0D),
                farmTarget
        );

        route.move(
                new Vec3(3.0D, groundY + 7.0D, -8.0D),
                farmTarget.add(0.0D, 0.0D, 2.0D),
                240
        );

        /*
         * ==================================================
         * 00:30–00:48 (600–960). Пасека и пчёлы.
         * Камера облетает пасеку по дуге.
         * ==================================================
         */
        route.cut(
                new Vec3(-18.0D, groundY + 12.0D, 42.0D),
                beeTarget
        );

        route.move(
                new Vec3(-2.0D, groundY + 9.0D, 32.0D),
                beeTarget,
                360
        );

        /*
         * ==================================================
         * 00:48–00:56 (960–1120). Приближённый вид деревни.
         * ==================================================
         */
        route.cut(
                new Vec3(centerX - 46.0D, roofY + 34.0D, centerZ - 34.0D),
                villageCenter
        );

        route.move(
                new Vec3(centerX - 38.0D, roofY + 28.0D, centerZ - 26.0D),
                villageCenter,
                160
        );

        /*
         * ==================================================
         * 00:56–01:06 (1120–1320). Отдаление от деревни.
         * ==================================================
         */
        route.cut(
                new Vec3(centerX + 42.0D, groundY + 48.0D, centerZ + 44.0D),
                villageCenter
        );

        route.move(
                new Vec3(centerX + 62.0D, groundY + 58.0D, centerZ + 64.0D),
                villageCenter,
                200
        );

        /*
         * ==================================================
         * 01:06–01:36 (1320–1920). Закат.
         * Медленное приближение к закатной точке.
         * ==================================================
         */
        route.cut(
                new Vec3(
                        sunsetPosition.x - 10.0D,
                        sunsetPosition.y + 4.0D,
                        sunsetPosition.z - 6.0D
                ),
                villageCenter
        );

        route.move(
                sunsetPosition,
                villageCenter,
                600
        );

        /*
         * ==================================================
         * 01:36–01:55 (1920–2300). Затемнение перед катастрофой.
         * Камера удерживается на последнем видимом кадре
         * (маршрут корректируется CinematicCameraBlackoutRouteMixin).
         * ==================================================
         */
        route.cut(sunsetPosition, villageCenter);
        route.move(sunsetPosition, villageCenter, 380);

        /*
         * ==================================================
         * 01:55–02:05 (2300–2500). Жители начинают убегать.
         * Резкая склейка к дороге, низкий следящий проезд.
         * ==================================================
         */
        route.cut(
                new Vec3(centerX - 38.0D, groundY + 12.0D, centerZ + 8.0D),
                roadTarget
        );

        route.move(
                new Vec3(centerX - 30.0D, groundY + 11.0D, centerZ + 3.0D),
                roadTarget.add(6.0D, 0.0D, -2.0D),
                200
        );

        /*
         * ==================================================
         * 02:05–02:15 (2500–2700). Метеоритный дождь.
         * Камера сначала смотрит в небо, затем опускает
         * взгляд на удары по деревне.
         * ==================================================
         */
        route.cut(
                new Vec3(centerX - 12.0D, groundY + 34.0D, centerZ - 38.0D),
                new Vec3(centerX, groundY + 78.0D, centerZ - 6.0D)
        );

        route.move(
                new Vec3(centerX - 4.0D, groundY + 40.0D, centerZ - 32.0D),
                new Vec3(centerX, groundY + 34.0D, centerZ),
                200
        );

        /*
         * ==================================================
         * 02:15–02:35 (2700–3100). Эндермены разрушают дома.
         * Три резкие склейки к разным домам деревни.
         * ==================================================
         */
        route.cut(
                new Vec3(houseA.x - 20.0D, groundY + 17.0D, houseA.z - 20.0D),
                houseA
        );

        route.move(
                new Vec3(houseA.x - 14.0D, groundY + 14.0D, houseA.z - 14.0D),
                houseA,
                130
        );

        route.cut(
                new Vec3(houseB.x + 22.0D, groundY + 18.0D, houseB.z - 16.0D),
                houseB
        );

        route.move(
                new Vec3(houseB.x + 15.0D, groundY + 15.0D, houseB.z - 10.0D),
                houseB,
                130
        );

        route.cut(
                new Vec3(houseC.x - 18.0D, groundY + 19.0D, houseC.z + 20.0D),
                houseC
        );

        route.move(
                new Vec3(houseC.x - 12.0D, groundY + 15.0D, houseC.z + 14.0D),
                houseC,
                140
        );

        /*
         * ==================================================
         * 02:35–02:55 (3100–3500). Панорама разрушающейся деревни.
         * ==================================================
         */
        route.cut(
                new Vec3(centerX + 60.0D, groundY + 46.0D, centerZ + 52.0D),
                villageCenter
        );

        route.move(
                new Vec3(centerX + 46.0D, groundY + 40.0D, centerZ + 40.0D),
                villageCenter,
                400
        );

        /*
         * ==================================================
         * 02:55–03:03 (3500–3660). Вращение эндерменов вокруг ядра.
         * Камера с противоположной стороны приближается
         * к точке схождения.
         * ==================================================
         */
        route.cut(
                new Vec3(
                        ANCHOR_X - 52.0D,
                        bedrockGroundY + 72.0D,
                        ANCHOR_Z - 52.0D
                ),
                new Vec3(
                        ANCHOR_X + 0.5D,
                        bedrockGroundY + 50.0D,
                        ANCHOR_Z + 0.5D
                )
        );

        route.move(
                new Vec3(
                        ANCHOR_X - 44.0D,
                        bedrockGroundY + 64.0D,
                        ANCHOR_Z - 44.0D
                ),
                new Vec3(
                        ANCHOR_X + 0.5D,
                        bedrockGroundY + 54.0D,
                        ANCHOR_Z + 0.5D
                ),
                160
        );

        /*
         * ==================================================
         * 03:03–03:10 (3660–3800). Первое падение и удар
         * бедрокового массива.
         * Взгляд следует за падающей сферой до земли.
         * ==================================================
         */
        route.cut(
                new Vec3(
                        ANCHOR_X + 52.0D,
                        bedrockGroundY + 66.0D,
                        ANCHOR_Z + 46.0D
                ),
                new Vec3(
                        ANCHOR_X + 0.5D,
                        bedrockGroundY + 56.0D,
                        ANCHOR_Z + 0.5D
                )
        );

        route.move(
                new Vec3(
                        ANCHOR_X + 48.0D,
                        bedrockGroundY + 56.0D,
                        ANCHOR_Z + 42.0D
                ),
                new Vec3(
                        ANCHOR_X + 0.5D,
                        bedrockGroundY + 4.0D,
                        ANCHOR_Z + 0.5D
                ),
                100
        );

        route.move(
                new Vec3(
                        ANCHOR_X + 44.0D,
                        bedrockGroundY + 50.0D,
                        ANCHOR_Z + 38.0D
                ),
                new Vec3(
                        ANCHOR_X + 0.5D,
                        bedrockGroundY + 4.0D,
                        ANCHOR_Z + 0.5D
                ),
                40
        );

        /*
         * ==================================================
         * 03:10–03:30 (3800–4200). Лежащее скопление.
         * Низкий облёт вокруг шара.
         * ==================================================
         */
        route.cut(
                new Vec3(
                        ANCHOR_X - 30.0D,
                        bedrockGroundY + 10.0D,
                        ANCHOR_Z - 24.0D
                ),
                new Vec3(
                        ANCHOR_X + 0.5D,
                        bedrockGroundY + 8.0D,
                        ANCHOR_Z + 0.5D
                )
        );

        route.move(
                new Vec3(
                        ANCHOR_X - 24.0D,
                        bedrockGroundY + 14.0D,
                        ANCHOR_Z + 26.0D
                ),
                new Vec3(
                        ANCHOR_X + 0.5D,
                        bedrockGroundY + 8.0D,
                        ANCHOR_Z + 0.5D
                ),
                400
        );

        /*
         * ==================================================
         * 03:30–03:50 (4200–4600). Второй обзор перед ударом.
         * ==================================================
         */
        route.cut(
                new Vec3(centerX + 70.0D, bedrockGroundY + 52.0D, centerZ + 8.0D),
                new Vec3(centerX, bedrockGroundY + 26.0D, centerZ)
        );

        route.move(
                new Vec3(centerX + 56.0D, bedrockGroundY + 46.0D, centerZ + 30.0D),
                new Vec3(centerX, bedrockGroundY + 22.0D, centerZ),
                400
        );

        /*
         * ==================================================
         * 03:50–04:00 (4600–4800). Подъём и повторный удар.
         * Взгляд поднимается за шаром, затем резко
         * опускается на точку удара.
         * ==================================================
         */
        route.cut(
                new Vec3(centerX + 34.0D, bedrockGroundY + 40.0D, centerZ - 34.0D),
                new Vec3(centerX + 0.5D, bedrockGroundY + 10.0D, centerZ + 0.5D)
        );

        route.move(
                new Vec3(centerX + 32.0D, bedrockGroundY + 38.0D, centerZ - 32.0D),
                new Vec3(centerX + 0.5D, bedrockGroundY + 20.0D, centerZ + 0.5D),
                30
        );

        route.move(
                new Vec3(centerX + 30.0D, bedrockGroundY + 34.0D, centerZ - 30.0D),
                new Vec3(centerX + 0.5D, bedrockGroundY + 4.0D, centerZ + 0.5D),
                30
        );

        route.move(
                new Vec3(centerX + 26.0D, bedrockGroundY + 30.0D, centerZ - 26.0D),
                new Vec3(centerX + 0.5D, bedrockGroundY + 4.0D, centerZ + 0.5D),
                140
        );

        /*
         * ==================================================
         * 04:00–04:10 (4800–5000). Бедрок начинает поглощать мир.
         * Склейка на противоположную часть карты.
         * ==================================================
         */
        route.cut(
                new Vec3(centerX - 72.0D, groundY + 62.0D, centerZ + 58.0D),
                new Vec3(centerX, groundY + 18.0D, centerZ)
        );

        route.move(
                new Vec3(centerX - 60.0D, groundY + 58.0D, centerZ + 50.0D),
                new Vec3(centerX, groundY + 14.0D, centerZ),
                200
        );

        /*
         * ==================================================
         * 04:10–04:30 (5000–5400). Бедроковая поверхность
         * и преобразование скопления.
         * ==================================================
         */
        route.cut(
                new Vec3(centerX + 72.0D, groundY + 56.0D, centerZ - 10.0D),
                new Vec3(centerX, groundY + 20.0D, centerZ)
        );

        route.move(
                new Vec3(centerX + 64.0D, groundY + 50.0D, centerZ + 10.0D),
                new Vec3(centerX, groundY + 18.0D, centerZ),
                400
        );

        /*
         * ==================================================
         * 04:30–04:50 (5400–5800). Исчезновение мира вокруг маяка.
         * ==================================================
         */
        route.cut(
                new Vec3(centerX + 58.0D, groundY + 56.0D, centerZ + 42.0D),
                new Vec3(centerX, groundY + 26.0D, centerZ)
        );

        route.move(
                new Vec3(centerX + 68.0D, groundY + 64.0D, centerZ + 56.0D),
                new Vec3(centerX, groundY + 20.0D, centerZ),
                400
        );

        /*
         * ==================================================
         * 04:50–05:17 (5800–6340). Высокая панорама
         * после появления маяка.
         * ==================================================
         */
        route.cut(
                new Vec3(centerX + 12.0D, groundY + 90.0D, centerZ + 12.0D),
                new Vec3(centerX, groundY + 6.0D, centerZ)
        );

        route.move(
                new Vec3(centerX + 30.0D, groundY + 78.0D, centerZ + 30.0D),
                new Vec3(centerX, groundY + 4.0D, centerZ),
                540
        );

        /*
         * ==================================================
         * 05:17–05:28 (6340–6560). Спокойный финальный ракурс
         * бедрокового ядра.
         * ==================================================
         */
        route.cut(
                new Vec3(
                        ANCHOR_X + 34.0D,
                        bedrockGroundY + 34.0D,
                        ANCHOR_Z + 38.0D
                ),
                new Vec3(
                        ANCHOR_X + 0.5D,
                        bedrockGroundY + 7.0D,
                        ANCHOR_Z + 0.5D
                )
        );

        route.move(
                new Vec3(
                        ANCHOR_X + 28.0D,
                        bedrockGroundY + 28.0D,
                        ANCHOR_Z + 32.0D
                ),
                new Vec3(
                        ANCHOR_X + 0.5D,
                        bedrockGroundY + 6.0D,
                        ANCHOR_Z + 0.5D
                ),
                220
        );

        /*
         * ==================================================
         * 05:28–05:31 (6560–6620). Резкий переход к кратеру
         * бездны: камера смотрит вниз, где открывается глаз.
         * ==================================================
         */
        Vec3 abyssEyeCenter =
                new Vec3(
                        ANCHOR_X + 0.5D,
                        bedrockGroundY - 28.0D,
                        ANCHOR_Z + 0.5D
                );

        route.cut(
                new Vec3(
                        ANCHOR_X + 44.0D,
                        bedrockGroundY + 30.0D,
                        ANCHOR_Z + 44.0D
                ),
                abyssEyeCenter
        );

        route.move(
                new Vec3(
                        ANCHOR_X + 30.0D,
                        bedrockGroundY + 14.0D,
                        ANCHOR_Z + 30.0D
                ),
                abyssEyeCenter,
                60
        );

        /*
         * ==================================================
         * 05:31–05:39 (6620–6780). Глаз раскрывается
         * и засасывает камеру к себе.
         * ==================================================
         */
        route.move(
                new Vec3(
                        ANCHOR_X + 14.0D,
                        bedrockGroundY - 6.0D,
                        ANCHOR_Z + 14.0D
                ),
                abyssEyeCenter,
                60
        );

        route.move(
                abyssEyeCenter.add(0.0D, 2.0D, 0.0D),
                abyssEyeCenter,
                100
        );

        /*
         * ==================================================
         * 05:39–05:56 (6780–6960). Чёрный экран:
         * камера удерживается в центре глаза,
         * звучит реплика рассказчика.
         * ==================================================
         */
        route.move(
                abyssEyeCenter.add(0.0D, 2.0D, 0.0D),
                abyssEyeCenter,
                180
        );

        List<CinematicCameraController.Keyframe> frames =
                route.build();

        int totalDuration = route.elapsedTicks();

        OneBlockPlus.LOGGER.info(
                "Cinematic story route created. Total duration: {} ticks ({} seconds).",
                totalDuration,
                totalDuration / 20
        );

        if (totalDuration != 6960) {
            OneBlockPlus.LOGGER.warn(
                    "Cinematic route duration differs from the expected 6960 ticks: {}.",
                    totalDuration
            );
        }

        return frames;
    }

    /**
     * Собирает маршрут из отдельных планов.
     *
     * cut() добавляет ключевой кадр с нулевой длительностью:
     * камера мгновенно телепортируется в новую точку карты.
     *
     * move() добавляет плавное движение к новой позе
     * за указанное количество тиков.
     */
    private static final class RouteBuilder {

        private final List<CinematicCameraController.Keyframe> frames =
                new ArrayList<>();

        private int elapsedTicks;

        private void cut(
                Vec3 position,
                Vec3 lookAt
        ) {
            frames.add(
                    new CinematicCameraController.Keyframe(
                            position,
                            lookAt,
                            0
                    )
            );
        }

        private void move(
                Vec3 position,
                Vec3 lookAt,
                int durationTicks
        ) {
            frames.add(
                    new CinematicCameraController.Keyframe(
                            position,
                            lookAt,
                            durationTicks
                    )
            );

            elapsedTicks += durationTicks;
        }

        private int elapsedTicks() {
            return elapsedTicks;
        }

        private List<CinematicCameraController.Keyframe> build() {
            return List.copyOf(frames);
        }
    }

    private static VillageBounds scanVillage(ServerLevel level) {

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

                int surfaceY = level.getHeight(
                        Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                        x,
                        z
                );

                int minimumY = Math.max(level.getMinY(), surfaceY - 32);
                boolean found = false;

                for (int y = surfaceY; y >= minimumY; y--) {

                    BlockPos position = new BlockPos(x, y, z);

                    if (!level.getBlockState(position).is(BlockTags.PLANKS)) {
                        continue;
                    }

                    found = true;
                    maxY = Math.max(maxY, y);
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

        return new VillageBounds(minX, maxX, minZ, maxZ, maxY);
    }

    private static int estimateGroundY(
            ServerLevel level,
            double centerX,
            double centerZ
    ) {

        int[] heights = new int[9];
        int index = 0;

        for (int offsetX = -8; offsetX <= 8; offsetX += 8) {
            for (int offsetZ = -8; offsetZ <= 8; offsetZ += 8) {
                heights[index++] = getSurfaceY(
                        level,
                        (int) Math.floor(centerX + offsetX),
                        (int) Math.floor(centerZ + offsetZ)
                );
            }
        }

        Arrays.sort(heights);
        return heights[4];
    }

    private static Vec3 targetAt(
            VillageBounds bounds,
            double fractionX,
            double fractionZ,
            int groundY
    ) {

        double x = bounds.minX()
                + (bounds.maxX() - bounds.minX()) * fractionX;

        double z = bounds.minZ()
                + (bounds.maxZ() - bounds.minZ()) * fractionZ;

        return new Vec3(x, groundY + 5.0D, z);
    }

    private static int getSurfaceY(ServerLevel level, int x, int z) {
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
