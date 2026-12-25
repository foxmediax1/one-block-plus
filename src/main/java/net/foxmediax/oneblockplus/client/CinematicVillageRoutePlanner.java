package net.foxmediax.oneblockplus.client;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Адаптирует кинематографический маршрут к фактическому ландшафту.
 *
 * Проверяет крыши, деревья и прочие препятствия вокруг траектории,
 * добавляет промежуточные ключевые кадры и обеспечивает запас высоты.
 */
public final class CinematicVillageRoutePlanner {

    /**
     * Максимальное горизонтальное расстояние между
     * соседними расчётными точками.
     */
    private static final double MAX_HORIZONTAL_STEP = 4.0D;

    /**
     * Радиус проверки препятствий вокруг траектории.
     */
    private static final int OBSTACLE_SCAN_RADIUS = 5;

    /**
     * Минимальное расстояние от препятствий до камеры.
     */
    private static final double CAMERA_CLEARANCE = 12.0D;

    /**
     * Дополнительный запас для плавной Hermite-интерполяции.
     */
    private static final double INTERPOLATION_MARGIN = 3.0D;

    private CinematicVillageRoutePlanner() {
    }

    /**
     * Перестраивает исходный маршрут с учётом реального ландшафта.
     *
     * Общая длительность исходных сегментов сохраняется:
     * время каждого сегмента распределяется между новыми точками.
     */
    public static List<CinematicCameraController.Keyframe> adapt(
            ServerLevel level,
            List<CinematicCameraController.Keyframe> originalPath
    ) {

        if (originalPath == null || originalPath.isEmpty()) {
            return List.of();
        }

        List<CinematicCameraController.Keyframe> adaptedPath =
                new ArrayList<>();

        CinematicCameraController.Keyframe first =
                originalPath.getFirst();

        Vec3 safeFirstPosition =
                applyClearance(
                        level,
                        first.position()
                );

        adaptedPath.add(
                new CinematicCameraController.Keyframe(
                        safeFirstPosition,
                        first.lookAt(),
                        first.durationTicks()
                )
        );

        for (int i = 1; i < originalPath.size(); i++) {

            CinematicCameraController.Keyframe from =
                    originalPath.get(i - 1);

            CinematicCameraController.Keyframe to =
                    originalPath.get(i);

            Vec3 safeFrom =
                    applyClearance(
                            level,
                            from.position()
                    );

            Vec3 safeTo =
                    applyClearance(
                            level,
                            to.position()
                    );

            double horizontalDistance =
                    Math.hypot(
                            safeTo.x - safeFrom.x,
                            safeTo.z - safeFrom.z
                    );

            int steps =
                    Math.max(
                            1,
                            (int) Math.ceil(
                                    horizontalDistance / MAX_HORIZONTAL_STEP
                            )
                    );

            int totalDuration =
                    to.durationTicks();

            /*
             * Не допускаем сегментов продолжительностью
             * меньше одного игрового тика.
             */
            if (totalDuration > 0) {

                steps = Math.min(
                        steps,
                        totalDuration
                );

            } else {

                steps = 1;
            }

            int baseDuration =
                    totalDuration / steps;

            int extraTicks =
                    totalDuration % steps;

            /*
             * Разбиваем сегмент на промежуточные точки.
             */
            for (int step = 1; step <= steps; step++) {

                double progress =
                        step / (double) steps;

                Vec3 interpolatedPosition =
                        interpolate(
                                safeFrom,
                                safeTo,
                                progress
                        );

                /*
                 * Повторно проверяем высоту каждой точки,
                 * поскольку между ключевыми кадрами могут
                 * находиться здания или деревья.
                 */
                Vec3 safePosition =
                        applyClearance(
                                level,
                                interpolatedPosition
                        );

                /*
                 * Направление взгляда также интерполируется,
                 * поэтому камера продолжает плавно следить
                 * за деревней во время изменения высоты.
                 */
                Vec3 lookAt =
                        interpolate(
                                from.lookAt(),
                                to.lookAt(),
                                progress
                        );

                int segmentDuration =
                        baseDuration
                                + (step <= extraTicks ? 1 : 0);

                adaptedPath.add(
                        new CinematicCameraController.Keyframe(
                                safePosition,
                                lookAt,
                                segmentDuration
                        )
                );
            }
        }

        return List.copyOf(adaptedPath);
    }

    /**
     * Поднимает камеру над ближайшими препятствиями,
     * если исходная позиция находится слишком низко.
     */
    private static Vec3 applyClearance(
            ServerLevel level,
            Vec3 position
    ) {

        int highestObstacle =
                getHighestObstacleY(
                        level,
                        position.x,
                        position.z
                );

        double minimumY =
                highestObstacle
                        + CAMERA_CLEARANCE
                        + INTERPOLATION_MARGIN;

        if (position.y >= minimumY) {
            return position;
        }

        return new Vec3(
                position.x,
                minimumY,
                position.z
        );
    }

    /**
     * Ищет самый высокий блок в области вокруг камеры.
     *
     * MOTION_BLOCKING учитывает не только здания,
     * но и листву деревьев.
     */
    private static int getHighestObstacleY(
            ServerLevel level,
            double x,
            double z
    ) {

        int centerX =
                (int) Math.floor(x);

        int centerZ =
                (int) Math.floor(z);

        int highestY =
                level.getMinY();

        for (int offsetX = -OBSTACLE_SCAN_RADIUS;
             offsetX <= OBSTACLE_SCAN_RADIUS;
             offsetX++) {

            for (int offsetZ = -OBSTACLE_SCAN_RADIUS;
                 offsetZ <= OBSTACLE_SCAN_RADIUS;
                 offsetZ++) {

                int surfaceY =
                        level.getHeight(
                                Heightmap.Types.MOTION_BLOCKING,
                                centerX + offsetX,
                                centerZ + offsetZ
                        );

                highestY =
                        Math.max(
                                highestY,
                                surfaceY
                        );
            }
        }

        return highestY;
    }

    /**
     * Линейная интерполяция двух трёхмерных точек.
     */
    private static Vec3 interpolate(
            Vec3 from,
            Vec3 to,
            double progress
    ) {

        return new Vec3(
                from.x + (to.x - from.x) * progress,
                from.y + (to.y - from.y) * progress,
                from.z + (to.z - from.z) * progress
        );
    }
}