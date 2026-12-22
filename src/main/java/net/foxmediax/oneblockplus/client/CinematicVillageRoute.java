
package net.foxmediax.oneblockplus.client;

import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class CinematicVillageRoute {

    private CinematicVillageRoute() {
    }

    /**
     * Создаёт маршрут пролёта камеры над деревней.
     *
     * Последняя точка возвращает игрока
     * на исходную позицию после теста.
     */
    public static List<CinematicCameraController.Keyframe> create(
            Vec3 returnPosition,
            Vec3 returnLookAt
    ) {

        Vec3 villageCenter =
                new Vec3(-18.0D, 50.0D, 0.0D);

        return List.of(

                // 1. Общий красивый план парящего острова.
                new CinematicCameraController.Keyframe(
                        new Vec3(-18.0D, 87.0D, -58.0D),
                        villageCenter,
                        0
                ),

                // 2. Пролёт возле первого дома и деревьев.
                new CinematicCameraController.Keyframe(
                        new Vec3(-48.0D, 59.0D, -27.0D),
                        new Vec3(-39.0D, 51.0D, -7.0D),
                        90
                ),

                // 3. Центральная площадь, рынок и мост.
                new CinematicCameraController.Keyframe(
                        new Vec3(-24.0D, 58.0D, -12.0D),
                        new Vec3(-16.0D, 50.0D, -2.0D),
                        80
                ),

                // 4. Фермы и работа жителей.
                new CinematicCameraController.Keyframe(
                        new Vec3(5.0D, 59.0D, -29.0D),
                        new Vec3(0.0D, 50.0D, -12.0D),
                        75
                ),

                // 5. Павильон, парк и фруктовый сад.
                new CinematicCameraController.Keyframe(
                        new Vec3(-3.0D, 60.0D, 32.0D),
                        new Vec3(-3.0D, 50.0D, 22.0D),
                        75
                ),

                // 6. Отдаление и общий вид деревни.
                new CinematicCameraController.Keyframe(
                        new Vec3(-16.0D, 105.0D, -72.0D),
                        villageCenter,
                        100
                ),

                // 7. Возвращение к игроку.
                new CinematicCameraController.Keyframe(
                        returnPosition,
                        returnLookAt,
                        80
                )
        );
    }
}
