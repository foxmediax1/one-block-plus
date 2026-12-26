package net.foxmediax.oneblockplus.client;

import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class CinematicVillageRoute {

    private static final Vec3 VILLAGE_CENTER =
            new Vec3(
                    -18.0D,
                    51.0D,
                    0.0D
            );

    private static final Vec3 LAST_BLOCK =
            new Vec3(
                    64.5D,
                    180.5D,
                    0.5D
            );

    /*
     * Камера находится с восточной стороны деревни
     * и смотрит на запад, через поселение.
     */
    private static final Vec3 EAST_OVERVIEW =
            new Vec3(
                    52.0D,
                    112.0D,
                    0.0D
            );

    /*
     * Камера расположена приблизительно в 1,5 раза ближе
     * к одиночному блоку, чем в исходном маршруте.
     */
    private static final Vec3 LAST_BLOCK_CAMERA =
            new Vec3(
                    56.5D,
                    177.5D,
                    -12.0D
            );

    private CinematicVillageRoute() {
    }

    /**
     * Основной фиксированный маршрут вступительной кат-сцены.
     *
     * Сохраняет существующие сегменты движения и их порядок.
     * Финальная камера теперь находится ближе к одиночному блоку.
     *
     * Основной маршрут обычно формируется
     * CinematicVillageRoutePlanner.
     */
    public static List<CinematicCameraController.Keyframe> createFixedIntro() {

        return List.of(

                /*
                 * 1. Общий обзор деревни.
                 */
                new CinematicCameraController.Keyframe(
                        new Vec3(
                                -18.0D,
                                98.0D,
                                -72.0D
                        ),
                        VILLAGE_CENTER,
                        0
                ),

                /*
                 * 2. Западная часть деревни.
                 */
                new CinematicCameraController.Keyframe(
                        new Vec3(
                                -66.0D,
                                76.0D,
                                -36.0D
                        ),
                        new Vec3(
                                -39.0D,
                                52.0D,
                                -7.0D
                        ),
                        180
                ),

                /*
                 * 3. Центральная площадь.
                 */
                new CinematicCameraController.Keyframe(
                        new Vec3(
                                -72.0D,
                                76.0D,
                                0.0D
                        ),
                        new Vec3(
                                -31.0D,
                                51.0D,
                                2.0D
                        ),
                        160
                ),

                /*
                 * 4. Фермы и огороды.
                 */
                new CinematicCameraController.Keyframe(
                        new Vec3(
                                -58.0D,
                                78.0D,
                                38.0D
                        ),
                        new Vec3(
                                0.0D,
                                51.0D,
                                -12.0D
                        ),
                        160
                ),

                /*
                 * 5. Южная часть деревни.
                 */
                new CinematicCameraController.Keyframe(
                        new Vec3(
                                -18.0D,
                                98.0D,
                                72.0D
                        ),
                        VILLAGE_CENTER,
                        160
                ),

                /*
                 * 6. Перемещение на восточную сторону.
                 */
                new CinematicCameraController.Keyframe(
                        EAST_OVERVIEW,
                        VILLAGE_CENTER,
                        200
                ),

                /*
                 * 7. Завершение движения.
                 */
                new CinematicCameraController.Keyframe(
                        EAST_OVERVIEW,
                        VILLAGE_CENTER,
                        1
                ),

                /*
                 * 8. Удержание панорамы перед катастрофой.
                 */
                new CinematicCameraController.Keyframe(
                        EAST_OVERVIEW,
                        VILLAGE_CENTER,
                        290
                ),

                /*
                 * 9. Разрушение первого дома.
                 */
                new CinematicCameraController.Keyframe(
                        new Vec3(
                                32.0D,
                                78.0D,
                                -7.0D
                        ),
                        new Vec3(
                                -39.0D,
                                52.0D,
                                -7.0D
                        ),
                        100
                ),

                /*
                 * 10. Разрушение второго дома.
                 */
                new CinematicCameraController.Keyframe(
                        new Vec3(
                                32.0D,
                                80.0D,
                                -18.0D
                        ),
                        new Vec3(
                                -23.0D,
                                52.0D,
                                -18.0D
                        ),
                        90
                ),

                /*
                 * 11. Разрушение третьего дома.
                 */
                new CinematicCameraController.Keyframe(
                        new Vec3(
                                32.0D,
                                85.0D,
                                12.0D
                        ),
                        new Vec3(
                                -23.0D,
                                52.0D,
                                12.0D
                        ),
                        90
                ),

                /*
                 * 12. Общая панорама разрушенной деревни.
                 */
                new CinematicCameraController.Keyframe(
                        EAST_OVERVIEW,
                        VILLAGE_CENTER,
                        100
                ),

                /*
                 * 13. Отдаление от руин.
                 */
                new CinematicCameraController.Keyframe(
                        new Vec3(
                                64.5D,
                                148.0D,
                                -48.0D
                        ),
                        LAST_BLOCK,
                        220
                ),

                /*
                 * 14. Приближение к последнему блоку.
                 */
                new CinematicCameraController.Keyframe(
                        LAST_BLOCK_CAMERA,
                        LAST_BLOCK,
                        120
                ),

                /*
                 * 15. Удержание финального кадра.
                 */
                new CinematicCameraController.Keyframe(
                        LAST_BLOCK_CAMERA,
                        LAST_BLOCK,
                        80
                )
        );
    }

    /**
     * Совместимость со старым вызовом маршрута.
     *
     * Используется постоянная резервная траектория,
     * а не маршрут, зависящий от позиции игрока.
     */
    public static List<CinematicCameraController.Keyframe> create(
            Vec3 returnPosition,
            Vec3 returnLookAt
    ) {

        return createFixedIntro();
    }
}