package net.foxmediax.oneblockplus.client;

/**
 * Управляет постепенным изменением цвета неба
 * во время вступительной кат-сцены.
 *
 * Смена оттенка начинается вместе с апокалипсисом,
 * затем небо постепенно приобретает тёмный
 * багрово-фиолетовый оттенок.
 */
public final class CinematicSkyColorController {

    /*
     * ==============================================
     * НАСТРОЙКИ ИЗМЕНЕНИЯ НЕБА
     * ==============================================
     */

    // Начало апокалипсиса на временной шкале кат-сцены.
    private static final int SKY_CHANGE_START_TICK = 2300;

    // Основная смена цвета завершается около появления бедрока.
    private static final int SKY_CHANGE_FULL_TICK = 3750;

    // После финального удара небо становится ещё темнее.
    private static final int SKY_DEEPEN_START_TICK = 4600;

    // Продолжительность дополнительного затемнения.
    private static final int SKY_DEEPEN_DURATION = 400;

    /*
     * ==============================================
     * ЦВЕТОВАЯ ПАЛИТРА
     * ==============================================
     */

    // Тёмный багрово-фиолетовый цвет неба.
    private static final int APOCALYPTIC_SKY_COLOR = 0x57243F;

    // Огненно-красный цвет восхода и заката.
    private static final int APOCALYPTIC_SUNSET_COLOR = 0xE94A2F;

    // Максимальная сила окрашивания основного неба.
    private static final float SKY_COLOR_STRENGTH = 0.88F;

    // Максимальная сила окрашивания линии горизонта.
    private static final float SUNSET_COLOR_STRENGTH = 0.96F;

    /*
     * ==============================================
     * СОСТОЯНИЕ
     * ==============================================
     */

    private static volatile boolean cinematicActive = false;

    private static volatile int elapsedTicks = 0;

    private CinematicSkyColorController() {
    }

    /*
     * ==============================================
     * ОБНОВЛЕНИЕ ТАЙМЕРА
     * ==============================================
     */

    /**
     * Вызывается каждый игровой тик из CinematicNarrationHud.
     *
     * @param active активна ли вступительная кат-сцена
     */
    public static void tick(boolean active) {

        if (!active) {

            cinematicActive = false;
            elapsedTicks = 0;

            return;
        }

        // Начало новой кат-сцены.
        if (!cinematicActive) {

            cinematicActive = true;
            elapsedTicks = 0;

            return;
        }

        // Не допускаем переполнения счётчика.
        if (elapsedTicks < Integer.MAX_VALUE) {
            elapsedTicks++;
        }
    }

    /*
     * ==============================================
     * ИНТЕНСИВНОСТЬ АПОКАЛИПСИСА
     * ==============================================
     */

    /**
     * Возвращает текущую интенсивность изменения неба.
     *
     * 0.0 — обычное небо.
     * 1.0 — полностью апокалиптический оттенок.
     */
    public static float getApocalypseIntensity() {

        if (!cinematicActive) {
            return 0.0F;
        }

        int tick = elapsedTicks;

        if (tick < SKY_CHANGE_START_TICK) {
            return 0.0F;
        }

        float mainProgress = smoothStep(
                (tick - SKY_CHANGE_START_TICK)
                        / (float) (
                        SKY_CHANGE_FULL_TICK
                                - SKY_CHANGE_START_TICK
                )
        );

        float deepeningProgress = smoothStep(
                (tick - SKY_DEEPEN_START_TICK)
                        / (float) SKY_DEEPEN_DURATION
        );

        /*
         * Основная смена оттенка постепенно достигает 82%.
         * После появления бедрока небо дополнительно темнеет.
         */
        float intensity =
                mainProgress * (0.82F + deepeningProgress * 0.18F);

        return clamp01(intensity);
    }

    /*
     * ==============================================
     * ПРИМЕНЕНИЕ ЦВЕТА
     * ==============================================
     */

    /**
     * Применяет апокалиптическое окрашивание
     * к состоянию рендеринга неба.
     */
    public static void applyToSky(
            net.minecraft.client.renderer.state.level.SkyRenderState state
    ) {

        if (state == null) {
            return;
        }

        float intensity = getApocalypseIntensity();

        if (intensity <= 0.001F) {
            return;
        }

        // Основное небо.
        state.skyColor = blendColor(
                state.skyColor,
                APOCALYPTIC_SKY_COLOR,
                intensity * SKY_COLOR_STRENGTH
        );

        // Область заката и восхода.
        state.sunriseAndSunsetColor = blendColor(
                state.sunriseAndSunsetColor,
                APOCALYPTIC_SUNSET_COLOR,
                intensity * SUNSET_COLOR_STRENGTH
        );
    }

    /*
     * ==============================================
     * СМЕШИВАНИЕ ЦВЕТОВ
     * ==============================================
     */

    /**
     * Смешивает два упакованных цвета.
     *
     * Формат:
     * 0xAARRGGBB
     *
     * Верхний байт сохраняется без изменений.
     */
    private static int blendColor(
            int originalColor,
            int targetColor,
            float amount
    ) {

        amount = clamp01(amount);

        int alpha = (originalColor >>> 24) & 0xFF;

        int originalRed =
                (originalColor >>> 16) & 0xFF;

        int originalGreen =
                (originalColor >>> 8) & 0xFF;

        int originalBlue =
                originalColor & 0xFF;

        int targetRed =
                (targetColor >>> 16) & 0xFF;

        int targetGreen =
                (targetColor >>> 8) & 0xFF;

        int targetBlue =
                targetColor & 0xFF;

        int red = interpolateChannel(
                originalRed,
                targetRed,
                amount
        );

        int green = interpolateChannel(
                originalGreen,
                targetGreen,
                amount
        );

        int blue = interpolateChannel(
                originalBlue,
                targetBlue,
                amount
        );

        return (alpha << 24)
                | (red << 16)
                | (green << 8)
                | blue;
    }

    /**
     * Плавное смешивание одного цветового канала.
     */
    private static int interpolateChannel(
            int from,
            int to,
            float amount
    ) {

        return clampColorChannel(
                Math.round(
                        from + (to - from) * amount
                )
        );
    }

    /*
     * ==============================================
     * МАТЕМАТИЧЕСКИЕ ФУНКЦИИ
     * ==============================================
     */

    /**
     * Плавная интерполяция без резких скачков.
     */
    private static float smoothStep(float value) {

        float x = clamp01(value);

        return x * x * (3.0F - 2.0F * x);
    }

    private static float clamp01(float value) {

        return Math.max(
                0.0F,
                Math.min(1.0F, value)
        );
    }

    private static int clampColorChannel(int value) {

        return Math.max(
                0,
                Math.min(255, value)
        );
    }
}