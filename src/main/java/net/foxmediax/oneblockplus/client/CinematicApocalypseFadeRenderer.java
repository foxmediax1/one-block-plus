package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import net.foxmediax.oneblockplus.core.CinematicApocalypseWorldManager;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

public final class CinematicApocalypseFadeRenderer {

    private static final int MAX_ALPHA = 255;

    private static final long FADE_IN_NANOS =
            450_000_000L;

    private static final long FADE_OUT_NANOS =
            900_000_000L;

    private static boolean fadeActive;
    private static boolean fadingOut;

    private static long transitionStartNanos;

    private static int currentAlpha;

    private CinematicApocalypseFadeRenderer() {
    }

    public static void render(
            GuiGraphicsExtractor graphics
    ) {

        Minecraft client =
                Minecraft.getInstance();

        if (client.level == null
                || !client.level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            reset();

            return;
        }

        boolean shattering =
                CinematicApocalypseWorldManager.isShattering();

        boolean voidReady =
                CinematicApocalypseWorldManager.isVoidReady();

        long now =
                System.nanoTime();

        /*
         * Начало очистки мира.
         */
        if (shattering) {

            if (!fadeActive || fadingOut) {
                beginFadeIn(now);
            }

            double progress =
                    Math.clamp(
                            (now - transitionStartNanos)
                                    / (double) FADE_IN_NANOS,
                            0.0D,
                            1.0D
                    );

            currentAlpha =
                    (int) (
                            MAX_ALPHA
                                    * smoothStep(progress)
                    );
        }

        /*
         * Очистка мира завершена.
         * Начинаем открывать экран.
         */
        else if (voidReady) {

            if (fadeActive && !fadingOut) {

                fadingOut = true;

                transitionStartNanos = now;
            }

            if (fadeActive && fadingOut) {

                double progress =
                        Math.clamp(
                                (now - transitionStartNanos)
                                        / (double) FADE_OUT_NANOS,
                                0.0D,
                                1.0D
                        );

                currentAlpha =
                        (int) (
                                MAX_ALPHA
                                        * (1.0D - smoothStep(progress))
                        );

                if (progress >= 1.0D) {

                    currentAlpha = 0;

                    fadeActive = false;
                    fadingOut = false;
                }
            }
        }

        /*
         * Кат-сцена прервана.
         * Убираем затемнение.
         */
        else {

            reset();

            return;
        }

        if (currentAlpha <= 0) {
            return;
        }

        int width =
                client.getWindow().getGuiScaledWidth();

        int height =
                client.getWindow().getGuiScaledHeight();

        int color =
                (currentAlpha << 24);

        graphics.fill(
                0,
                0,
                width,
                height,
                color
        );
    }

    private static void beginFadeIn(long now) {

        fadeActive = true;
        fadingOut = false;

        transitionStartNanos = now;

        currentAlpha = 0;
    }

    private static double smoothStep(double value) {

        double clamped =
                Math.clamp(
                        value,
                        0.0D,
                        1.0D
                );

        return clamped
                * clamped
                * (3.0D - 2.0D * clamped);
    }

    private static void reset() {

        fadeActive = false;
        fadingOut = false;

        transitionStartNanos = 0L;

        currentAlpha = 0;
    }
}