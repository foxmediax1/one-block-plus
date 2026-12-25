package net.foxmediax.oneblockplus.client;

import net.minecraft.server.level.ServerLevel;

import java.util.List;

/**
 * Планировщик маршрута камеры для стандартной деревни Minecraft.
 *
 * Использует маршрут, высоты которого рассчитываются
 * по фактической поверхности кинематографического измерения.
 */
public final class CinematicVillageRoutePlanner {

    private CinematicVillageRoutePlanner() {
    }

    /**
     * Возвращает маршрут с адаптированными высотами.
     *
     * Геометрия маршрута рассчитывается в
     * CinematicCameraController.createGeneratedVillagePath().
     */
    public static List<CinematicCameraController.Keyframe> adapt(
            ServerLevel level,
            List<CinematicCameraController.Keyframe> originalPath
    ) {

        if (originalPath == null || originalPath.isEmpty()) {

            return CinematicVillageRoute.createFixedIntro();
        }

        return List.copyOf(originalPath);
    }
}