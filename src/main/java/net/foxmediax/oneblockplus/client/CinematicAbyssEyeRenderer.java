package net.foxmediax.oneblockplus.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/**
 * Рисует демонический фиолетово-белый глаз,
 * который открывается на дне кратера бездны
 * и засасывает камеру к себе.
 */
public final class CinematicAbyssEyeRenderer {

    /*
     * Временные границы на общей шкале кат-сцены.
     */
    public static final double EYE_START_TICK = 6560.0D;
    public static final double EYE_FULL_OPEN_TICK = 6620.0D;
    public static final double EYE_SUCTION_START_TICK = 6620.0D;
    public static final double EYE_END_TICK = 6780.0D;

    private CinematicAbyssEyeRenderer() {
    }

    /**
     * Рисует глаз, если сцена находится в фазе кратера бездны.
     */
    public static void render(
            GuiGraphicsExtractor graphics,
            int screenWidth,
            int screenHeight,
            double elapsedTicks
    ) {

        if (elapsedTicks < EYE_START_TICK
                || elapsedTicks >= EYE_END_TICK) {
            return;
        }

        double openProgress =
                Math.clamp(
                        (elapsedTicks - EYE_START_TICK)
                                / (EYE_FULL_OPEN_TICK - EYE_START_TICK),
                        0.0D,
                        1.0D
                );

        openProgress = smoothStep(openProgress);

        double suctionProgress =
                Math.clamp(
                        (elapsedTicks - EYE_SUCTION_START_TICK)
                                / (EYE_END_TICK - EYE_SUCTION_START_TICK),
                        0.0D,
                        1.0D
                );

        suctionProgress = smoothStep(suctionProgress);

        double centerX = screenWidth / 2.0D;
        double centerY = screenHeight * 0.58D;

        /*
         * Глаз раскрывается на всю ширину кратера
         * и увеличивается по мере приближения камеры.
         */
        double eyeHalfWidth =
                screenWidth * (0.46D + 0.16D * suctionProgress);

        double eyeHalfHeight =
                screenHeight * (0.28D + 0.10D * suctionProgress)
                        * openProgress;

        if (eyeHalfHeight < 1.0D) {
            return;
        }

        /*
         * Внешнее фиолетовое свечение.
         */
        fillEllipse(
                graphics,
                screenWidth,
                screenHeight,
                centerX,
                centerY,
                eyeHalfWidth * 1.14D,
                eyeHalfHeight * 1.42D,
                0x557A2BFF
        );

        /*
         * Тёмная оболочка глаза.
         */
        fillEllipse(
                graphics,
                screenWidth,
                screenHeight,
                centerX,
                centerY,
                eyeHalfWidth,
                eyeHalfHeight,
                0xFF1B0530
        );

        /*
         * Бело-фиолетовая радужка.
         */
        double irisRadius =
                Math.min(eyeHalfWidth, eyeHalfHeight) * 0.62D;

        fillEllipse(
                graphics,
                screenWidth,
                screenHeight,
                centerX,
                centerY,
                irisRadius,
                irisRadius,
                0xFFF0E6FF
        );

        fillEllipse(
                graphics,
                screenWidth,
                screenHeight,
                centerX,
                centerY,
                irisRadius * 0.78D,
                irisRadius * 0.78D,
                0xFFD9B8FF
        );

        /*
         * Вертикальный щелевидный зрачок.
         */
        fillEllipse(
                graphics,
                screenWidth,
                screenHeight,
                centerX,
                centerY,
                irisRadius * 0.20D,
                irisRadius * 0.86D,
                0xFF14001F
        );

        /*
         * Блик.
         */
        fillEllipse(
                graphics,
                screenWidth,
                screenHeight,
                centerX - irisRadius * 0.28D,
                centerY - irisRadius * 0.30D,
                irisRadius * 0.14D,
                irisRadius * 0.14D,
                0xFFFFFFFF
        );

        /*
         * Фиолетовая пелена засасывания.
         */
        if (suctionProgress > 0.0D) {

            int alpha =
                    (int) (140.0D * suctionProgress);

            if (alpha > 0) {
                graphics.fill(
                        0,
                        0,
                        screenWidth,
                        screenHeight,
                        (alpha << 24) | 0x3A0A66
                );
            }
        }
    }

    private static void fillEllipse(
            GuiGraphicsExtractor graphics,
            int screenWidth,
            int screenHeight,
            double centerX,
            double centerY,
            double radiusX,
            double radiusY,
            int color
    ) {

        if (radiusX < 0.5D || radiusY < 0.5D) {
            return;
        }

        int minY =
                Math.max(
                        0,
                        (int) Math.floor(centerY - radiusY)
                );

        int maxY =
                Math.min(
                        screenHeight,
                        (int) Math.ceil(centerY + radiusY)
                );

        /*
         * Шаг 2 пикселя по вертикали уменьшает количество
         * вызовов отрисовки без заметной разницы.
         */
        for (int y = minY; y < maxY; y += 2) {

            double normalizedY =
                    (y + 1.0D - centerY) / radiusY;

            double inner =
                    1.0D - normalizedY * normalizedY;

            if (inner <= 0.0D) {
                continue;
            }

            double halfWidth =
                    radiusX * Math.sqrt(inner);

            int x1 =
                    Math.max(
                            0,
                            (int) Math.floor(centerX - halfWidth)
                    );

            int x2 =
                    Math.min(
                            screenWidth,
                            (int) Math.ceil(centerX + halfWidth)
                    );

            if (x2 > x1) {
                graphics.fill(
                        x1,
                        y,
                        x2,
                        Math.min(screenHeight, y + 2),
                        color
                );
            }
        }
    }

    private static double smoothStep(double value) {
        return value * value * (3.0D - 2.0D * value);
    }
}
