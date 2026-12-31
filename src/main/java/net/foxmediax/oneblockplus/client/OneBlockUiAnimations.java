package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class OneBlockUiAnimations {

    private static final long SCREEN_APPEAR_DURATION = 560L;

    private static Screen activeScreen;
    private static long screenStartTime;

    private OneBlockUiAnimations() {
    }

    public static long nowMillis() {
        return System.nanoTime() / 1_000_000L;
    }

    /**
     * Прогресс появления текущего экрана.
     */
    public static float progress(Screen screen) {

        long now = nowMillis();

        if (screen != activeScreen) {

            activeScreen = screen;
            screenStartTime = now;
        }

        float progress =
                (now - screenStartTime)
                        / (float) SCREEN_APPEAR_DURATION;

        return easeOutCubic(progress);
    }

    /**
     * Плавное появление экранов One Block+.
     */
    public static void renderScreenTransition(
            Screen screen,
            GuiGraphicsExtractor graphics
    ) {

        if (!isAnimatedScreen(screen)) {
            return;
        }

        float progress = progress(screen);

        int width =
                Minecraft.getInstance()
                        .getWindow()
                        .getGuiScaledWidth();

        int height =
                Minecraft.getInstance()
                        .getWindow()
                        .getGuiScaledHeight();

        /*
         * Плавное исчезновение тёмной маски.
         */
        int overlayAlpha =
                Math.round((1.0F - progress) * 145.0F);

        if (overlayAlpha > 0) {

            graphics.fill(
                    0,
                    0,
                    width,
                    height,
                    overlayAlpha << 24
            );
        }

        /*
         * Небольшие плавающие пиксели.
         */
        drawAmbientPixels(
                graphics,
                width,
                height
        );
    }

    /**
     * Проверяет, должен ли экран использовать анимации One Block+.
     *
     * Специальные экраны приветствия и кат-сцены исключены.
     */
    private static boolean isAnimatedScreen(Screen screen) {

        if (screen == null) {
            return false;
        }

        String name =
                screen.getClass().getSimpleName();

        if (name.equals("WelcomeScreen")
                || name.equals("CinematicLoadingScreen")
                || name.equals("OneBlockStartupLoadingScreen")) {

            return false;
        }

        if (name.equals("OneBlockMainMenuScreen")
                || name.equals("OneBlockPauseMenuScreen")
                || name.equals("OneBlockSettingsScreen")
                || name.equals("OneBlockWorldSelectionScreen")
                || name.equals("AdminPanelScreen")) {

            return true;
        }

        return OneBlockMenuPainter.shouldStyleVanillaPage(screen)
                || OneBlockMenuPainter.shouldStyleVanillaWidgets(screen)
                || name.endsWith("OptionsScreen")
                || name.endsWith("SettingsScreen")
                || name.endsWith("ControlsScreen")
                || name.endsWith("CustomizationScreen");
    }

    /**
     * Декоративные пиксели на фоне.
     */
    private static void drawAmbientPixels(
            GuiGraphicsExtractor graphics,
            int width,
            int height
    ) {

        long time = nowMillis();

        int usableWidth = Math.max(1, width - 32);
        int usableHeight = Math.max(1, height - 64);

        for (int i = 0; i < 10; i++) {

            int x = 16 + Math.floorMod(
                    (int) (i * 83L + time / 37L),
                    usableWidth
            );

            int y = 24 + Math.floorMod(
                    (int) (i * 47L + time / 61L),
                    usableHeight
            );

            float pulse =
                    (float) (
                            0.5
                                    + 0.5 * Math.sin(
                                    time / 420.0 + i
                            )
                    );

            int alpha =
                    8 + Math.round(pulse * 17.0F);

            int color =
                    (alpha << 24) | 0x009DBB72;

            graphics.fill(
                    x,
                    y,
                    x + 2,
                    y + 2,
                    color
            );
        }
    }

    public static float easeOutCubic(float value) {

        float t = clamp(value);

        return 1.0F
                - (float) Math.pow(1.0F - t, 3.0F);
    }

    public static float clamp(float value) {

        return Math.max(
                0.0F,
                Math.min(1.0F, value)
        );
    }

    /**
     * Изменяет прозрачность цвета.
     */
    public static int multiplyAlpha(
            int color,
            float multiplier
    ) {

        float alpha =
                clamp(multiplier);

        int originalAlpha =
                (color >>> 24) & 0xFF;

        int newAlpha =
                Math.round(originalAlpha * alpha);

        return (color & 0x00FFFFFF)
                | (newAlpha << 24);
    }

    /**
     * Смешивает два ARGB-цвета.
     */
    public static int blend(
            int from,
            int to,
            float amount
    ) {

        float t = clamp(amount);

        int a1 = (from >>> 24) & 0xFF;
        int r1 = (from >>> 16) & 0xFF;
        int g1 = (from >>> 8) & 0xFF;
        int b1 = from & 0xFF;

        int a2 = (to >>> 24) & 0xFF;
        int r2 = (to >>> 16) & 0xFF;
        int g2 = (to >>> 8) & 0xFF;
        int b2 = to & 0xFF;

        int a = Math.round(a1 + (a2 - a1) * t);
        int r = Math.round(r1 + (r2 - r1) * t);
        int g = Math.round(g1 + (g2 - g1) * t);
        int b = Math.round(b1 + (b2 - b1) * t);

        return (a << 24)
                | (r << 16)
                | (g << 8)
                | b;
    }
}