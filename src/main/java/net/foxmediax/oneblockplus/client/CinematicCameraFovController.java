package net.foxmediax.oneblockplus.client;

import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;

import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

public final class CinematicCameraFovController {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static final FovKeyframe[] KEYFRAMES = {

            new FovKeyframe(0, 0.97F),

            new FovKeyframe(1320, 1.00F),

            new FovKeyframe(1920, 0.94F),

            new FovKeyframe(2300, 1.04F),

            new FovKeyframe(2500, 1.13F),

            new FovKeyframe(3500, 0.96F),

            new FovKeyframe(4600, 1.18F),

            new FovKeyframe(5000, 0.92F),

            new FovKeyframe(6000, 1.05F),

            new FovKeyframe(6500, 1.12F),

            new FovKeyframe(6580, 0.78F),

            new FovKeyframe(7260, 0.92F),

            new FovKeyframe(7380, 1.00F)
    };

    private static int trackedEntityId = -1;

    private static long startTimeNanos;

    private CinematicCameraFovController() {
    }

    private record FovKeyframe(
            double tick,
            float multiplier
    ) {
    }

    public static float getMultiplier(Entity cameraEntity) {

        if (!(cameraEntity instanceof Display.BlockDisplay)
                || !cameraEntity.level().dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            reset();

            return 1.0F;
        }

        int entityId =
                cameraEntity.getId();

        /*
         * При появлении новой камеры
         * начинается новая временная шкала.
         */
        if (trackedEntityId != entityId
                || startTimeNanos == 0L) {

            trackedEntityId = entityId;

            startTimeNanos =
                    System.nanoTime();
        }

        double elapsedTicks =
                (System.nanoTime() - startTimeNanos)
                        / NANOS_PER_TICK;

        return sample(elapsedTicks);
    }

    private static float sample(double elapsedTicks) {

        if (elapsedTicks <= KEYFRAMES[0].tick()) {
            return KEYFRAMES[0].multiplier();
        }

        for (int i = 1; i < KEYFRAMES.length; i++) {

            FovKeyframe previous =
                    KEYFRAMES[i - 1];

            FovKeyframe current =
                    KEYFRAMES[i];

            if (elapsedTicks > current.tick()) {
                continue;
            }

            double progress =
                    (elapsedTicks - previous.tick())
                            / (current.tick() - previous.tick());

            double eased =
                    smoothStep(progress);

            return (float) (
                    previous.multiplier()
                            + (
                            current.multiplier()
                                    - previous.multiplier()
                    ) * eased
            );
        }

        return KEYFRAMES[
                KEYFRAMES.length - 1
                ].multiplier();
    }

    private static double smoothStep(double value) {

        double t =
                Math.clamp(
                        value,
                        0.0D,
                        1.0D
                );

        return t * t * (3.0D - 2.0D * t);
    }

    private static void reset() {

        trackedEntityId = -1;

        startTimeNanos = 0L;
    }
}