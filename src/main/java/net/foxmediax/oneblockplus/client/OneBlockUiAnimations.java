package net.foxmediax.oneblockplus.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class OneBlockUiAnimations {

    private static final long SCREEN_APPEAR_DURATION = 680L;

    private static Screen activeScreen;
    private static long screenStartTime;

    private OneBlockUiAnimations() {
    }

    public static long nowMillis() {
        return System.nanoTime() / 1_000_000L;
    }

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

    public static void renderScreenTransition(
            Screen screen,
            GuiGraphicsExtractor graphics
    ) {

        if (!isAnimatedScreen(screen)) {
            return;
        }

        float screenProgress =
                progress(screen);

        int width = screen.width;
        int height = screen.height;

        if (width <= 0 || height <= 0) {
            return;
        }

        long now = nowMillis();

        if (screenProgress < 0.999F) {

            int tileSize = 48;

            int columns =
                    (width + tileSize - 1) / tileSize;

            int rows =
                    (height + tileSize - 1) / tileSize;

            for (int row = 0; row < rows; row++) {

                for (int column = 0; column < columns; column++) {

                    float horizontal =
                            column / (float) Math.max(1, columns - 1);

                    float vertical =
                            row / (float) Math.max(1, rows - 1);

                    float delay =
                            (horizontal * 0.48F + vertical * 0.52F)
                                    * 0.16F;

                    float localProgress =
                            clamp(
                                    (screenProgress - delay)
                                            / (1.0F - delay)
                            );

                    float cover =
                            1.0F - easeOutCubic(localProgress);

                    int alpha =
                            Math.round(220.0F * cover);

                    if (alpha <= 1) {
                        continue;
                    }

                    int x =
                            column * tileSize;

                    int y =
                            row * tileSize;

                    int right =
                            Math.min(width, x + tileSize);

                    int bottom =
                            Math.min(height, y + tileSize);

                    int darkBlock =
                            (alpha << 24) | 0x000B160A;

                    int grass =
                            (Math.round(alpha * 0.9F) << 24)
                                    | 0x006D9147;

                    int dirt =
                            (Math.round(alpha * 0.75F) << 24)
                                    | 0x005D422E;

                    graphics.fill(
                            x,
                            y,
                            right,
                            bottom,
                            darkBlock
                    );

                    graphics.fill(
                            x,
                            y,
                            right,
                            Math.min(bottom, y + 4),
                            grass
                    );

                    graphics.fill(
                            x,
                            Math.max(y, bottom - 3),
                            right,
                            bottom,
                            dirt
                    );
                }
            }
        }

        if (screenProgress > 0.18F
                && screenProgress < 0.98F) {

            drawFallingLeaves(
                    graphics,
                    width,
                    height,
                    now,
                    screenProgress
            );
        }
    }

    private static boolean isAnimatedScreen(Screen screen) {

        if (screen == null) {
            return false;
        }

        String name =
                screen.getClass().getSimpleName();

        if (name.equals("WelcomeScreen")
                || name.equals("CinematicLoadingScreen")
                || name.equals("OneBlockStartupLoadingScreen")
                || name.equals("LoadingOverlay")) {

            return false;
        }

        if (name.equals("OneBlockMainMenuScreen")
                || name.equals("OneBlockPauseMenuScreen")
                || name.equals("OneBlockSettingsScreen")
                || name.equals("OneBlockWorldSelectionScreen")
                || name.equals("AdminPanelScreen")) {

            return true;
        }

        return OneBlockMenuBackground.shouldRenderVanillaBackground(screen)
                || name.endsWith("OptionsScreen")
                || name.endsWith("SettingsScreen")
                || name.endsWith("ControlsScreen")
                || name.endsWith("CustomizationScreen");
    }

    private static void drawFallingLeaves(
            GuiGraphicsExtractor graphics,
            int width,
            int height,
            long now,
            float screenProgress
    ) {

        float visibility =
                clamp(
                        Math.min(
                                screenProgress / 0.25F,
                                (1.0F - screenProgress) / 0.30F
                        )
                );

        int usableWidth =
                Math.max(1, width + 32);

        int usableHeight =
                Math.max(1, height + 16);

        for (int i = 0; i < 7; i++) {

            int x =
                    Math.floorMod(
                            (int) (i * 137L + now / 34L),
                            usableWidth
                    ) - 16;

            int y =
                    Math.floorMod(
                            (int) (i * 67L + now / 52L),
                            usableHeight
                    ) - 8;

            float sway =
                    (float) Math.sin(now / 170.0 + i * 1.7);

            x += Math.round(sway * 5.0F);

            int color =
                    switch (i % 4) {
                        case 0 -> 0xFF91B569;
                        case 1 -> 0xFFB9C97B;
                        case 2 -> 0xFFD58EAC;
                        default -> 0xFFE0B66B;
                    };

            int visibleColor =
                    multiplyAlpha(
                            color,
                            visibility * 0.8F
                    );

            graphics.fill(
                    x,
                    y,
                    x + 3,
                    y + 2,
                    visibleColor
            );

            graphics.fill(
                    x + 1,
                    y + 2,
                    x + 3,
                    y + 4,
                    visibleColor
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

    public static int blend(
            int from,
            int to,
            float amount
    ) {

        float t =
                clamp(amount);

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