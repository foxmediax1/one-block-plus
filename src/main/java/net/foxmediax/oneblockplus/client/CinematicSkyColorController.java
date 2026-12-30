package net.foxmediax.oneblockplus.client;

public final class CinematicSkyColorController {

    private static final double NANOS_PER_TICK =
            50_000_000.0D;

    private static final double APOCALYPSE_START_TICK =
            2300.0D;

    private static final double COLOR_TRANSITION_TICKS =
            220.0D;

    private static final double COLOR_FADE_START_TICK =
            7300.0D;

    private static final double COLOR_FADE_TICKS =
            80.0D;

    private static volatile long sceneStartNanos;

    private static boolean previousActive;

    private CinematicSkyColorController() {
    }

    /**
     * Синхронизация с временной шкалой кат-сцены.
     */
    public static void tick(boolean cinematicActive) {

        if (cinematicActive && !previousActive) {

            sceneStartNanos =
                    System.nanoTime();
        }

        if (!cinematicActive && previousActive) {

            sceneStartNanos = 0L;
        }

        previousActive = cinematicActive;
    }

    /**
     * Возвращает степень окрашивания неба.
     */
    public static float getTintStrength() {

        long start =
                sceneStartNanos;

        if (start <= 0L) {
            return 0.0F;
        }

        double elapsedTicks =
                (System.nanoTime() - start)
                        / NANOS_PER_TICK;

        if (elapsedTicks < APOCALYPSE_START_TICK) {
            return 0.0F;
        }

        double fadeIn =
                smoothStep(
                        (
                                elapsedTicks
                                        - APOCALYPSE_START_TICK
                        ) / COLOR_TRANSITION_TICKS
                );

        double fadeOut =
                1.0D;

        if (elapsedTicks >= COLOR_FADE_START_TICK) {

            fadeOut =
                    1.0D - smoothStep(
                            (
                                    elapsedTicks
                                            - COLOR_FADE_START_TICK
                            ) / COLOR_FADE_TICKS
                    );
        }

        return (float) (
                0.88D
                        * fadeIn
                        * fadeOut
        );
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
}