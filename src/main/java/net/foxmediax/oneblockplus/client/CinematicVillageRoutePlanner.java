package net.foxmediax.oneblockplus.client;

import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Выбирает постоянный кинематографический маршрут One Block+.
 *
 * Ранее этот класс пытался адаптировать маршрут
 * к случайным высотам окружающих построек.
 *
 * Теперь используется заранее подготовленный макет деревни,
 * поэтому маршрут всегда имеет фиксированные координаты.
 */
public final class CinematicVillageRoutePlanner {

    private CinematicVillageRoutePlanner() {
    }

    /**
     * Возвращает фиксированный маршрут.
     *
     * Параметры level и originalPath оставлены,
     * чтобы не менять существующий вызов в
     * CinematicCameraController.java.
     */
    public static List<CinematicCameraController.Keyframe> adapt(
            ServerLevel level,
            List<CinematicCameraController.Keyframe> originalPath
    ) {

        return CinematicVillageRoute.createFixedIntro();
    }
}