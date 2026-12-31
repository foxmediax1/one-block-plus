package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Set;

public final class OneBlockMenuTheme {

    private static final Set<String> CORE_SCREENS = Set.of(
            "TitleScreen",
            "PauseScreen",
            "OptionsScreen",

            "SelectWorldScreen",
            "CreateWorldScreen",
            "EditWorldScreen",
            "OptimizeWorldScreen",

            "MultiplayerScreen",
            "DirectJoinServerScreen",
            "ManageServerScreen",
            "EditServerScreen",

            "LanguageSelectScreen",
            "AccessibilityOptionsScreen",
            "SkinCustomizationScreen",
            "VideoSettingsScreen",
            "SoundOptionsScreen",
            "KeyBindsScreen",
            "ChatOptionsScreen",
            "MouseSettingsScreen",
            "TelemetryInfoScreen"
    );

    private static final int COLOR_PANEL =
            0xB5091008;

    private static final int COLOR_BORDER =
            0xFF627C48;

    private static final int COLOR_ACCENT =
            0xFFA8C77B;

    private static final int COLOR_TEXT =
            0xFFE8EFD9;

    private static final int COLOR_SUBTITLE =
            0xFF91A77B;

    private OneBlockMenuTheme() {
    }

    /**
     * Проверяет, нужен ли дополнительный заголовок.
     *
     * Не рисуем второй заголовок на экранах, которые
     * уже оформляются OneBlockMenuPainter или своей панелью.
     */
    public static boolean isThemedScreen(
            Screen screen
    ) {

        if (screen == null) {
            return false;
        }

        String name =
                screen.getClass().getSimpleName();

        /*
         * Собственные экраны имеют собственную композицию.
         */
        if (name.equals("OneBlockMainMenuScreen")
                || name.equals("OneBlockPauseMenuScreen")
                || name.equals("OneBlockSettingsScreen")
                || name.equals("OneBlockWorldSelectionScreen")
                || name.equals("OneBlockStartupLoadingScreen")
                || name.equals("CinematicLoadingScreen")
                || name.equals("WelcomeScreen")
                || name.equals("AdminPanelScreen")) {

            return false;
        }

        /*
         * Эти страницы уже получают заголовок из Painter.
         * Не допускаем двух логотипов в одном месте.
         */
        if (OneBlockMenuPainter.shouldStyleVanillaPage(screen)
                || OneBlockMenuPainter.shouldStyleVanillaWidgets(screen)) {

            return false;
        }

        if (CORE_SCREENS.contains(name)) {
            return true;
        }

        /*
         * Поддержка дополнительных экранов настроек,
         * которые могут появиться из других модов.
         */
        return name.endsWith("OptionsScreen")
                || name.endsWith("ControlsScreen")
                || name.endsWith("CustomizationScreen");
    }

    /*
     * ==============================================
     * НАЗВАНИЕ РАЗДЕЛА
     * ==============================================
     */

    private static String getSection(
            Screen screen
    ) {

        String name =
                screen.getClass().getSimpleName();

        return switch (name) {

            case "TitleScreen" ->
                    "MAIN MENU";

            case "PauseScreen" ->
                    "GAME PAUSED";

            case "SelectWorldScreen" ->
                    "WORLD SELECTION";

            case "CreateWorldScreen" ->
                    "CREATE WORLD";

            case "EditWorldScreen" ->
                    "WORLD SETTINGS";

            case "OptimizeWorldScreen" ->
                    "WORLD OPTIMIZATION";

            case "MultiplayerScreen",
                 "DirectJoinServerScreen",
                 "ManageServerScreen",
                 "EditServerScreen" ->
                    "MULTIPLAYER";

            case "OptionsScreen",
                 "VideoSettingsScreen",
                 "SoundOptionsScreen",
                 "AccessibilityOptionsScreen",
                 "LanguageSelectScreen",
                 "KeyBindsScreen",
                 "ChatOptionsScreen",
                 "MouseSettingsScreen",
                 "SkinCustomizationScreen" ->
                    "SETTINGS";

            default -> {

                if (name.endsWith("OptionsScreen")
                        || name.endsWith("ControlsScreen")
                        || name.endsWith("CustomizationScreen")) {

                    yield "SETTINGS";
                }

                yield "ONE BLOCK+ INTERFACE";
            }
        };
    }

    /*
     * ==============================================
     * ФИРМЕННАЯ ПАНЕЛЬ
     * ==============================================
     */

    public static void renderHeader(
            Screen screen,
            GuiGraphicsExtractor graphics
    ) {

        if (!isThemedScreen(screen)) {
            return;
        }

        Minecraft minecraft =
                Minecraft.getInstance();

        int screenWidth =
                minecraft.getWindow().getGuiScaledWidth();

        int panelRight =
                Math.min(
                        148,
                        screenWidth - 8
                );

        if (panelRight <= 80) {
            return;
        }

        long now =
                OneBlockUiAnimations.nowMillis();

        float pulse =
                (float) (
                        0.5
                                + 0.5 * Math.sin(now / 700.0)
                );

        int accent =
                OneBlockUiAnimations.blend(
                        COLOR_ACCENT,
                        0xFFD5EAA7,
                        pulse * 0.28F
                );

        graphics.fill(
                8,
                6,
                panelRight,
                29,
                COLOR_PANEL
        );

        graphics.fill(
                8,
                6,
                10,
                29,
                accent
        );

        graphics.fill(
                10,
                28,
                panelRight,
                29,
                COLOR_BORDER
        );

        /*
         * Пиксельный знак.
         */
        graphics.fill(
                16,
                10,
                21,
                15,
                0xFFA9C77C
        );

        graphics.fill(
                22,
                10,
                27,
                15,
                0xFF769A56
        );

        graphics.fill(
                16,
                16,
                21,
                21,
                0xFF769A56
        );

        graphics.fill(
                22,
                16,
                27,
                21,
                0xFFC4DA97
        );

        graphics.text(
                minecraft.font,
                Component.literal("ONE BLOCK+"),
                34,
                9,
                COLOR_TEXT,
                true
        );

        graphics.text(
                minecraft.font,
                Component.literal(getSection(screen)),
                34,
                19,
                COLOR_SUBTITLE,
                false
        );

        int lineRight =
                Math.max(8, screenWidth - 8);

        graphics.fill(
                8,
                31,
                lineRight,
                32,
                0x384F693D
        );

        /*
         * Небольшой движущийся акцент на линии.
         */
        int travel =
                Math.max(1, lineRight - 8);

        int sweepX =
                8 + Math.floorMod(
                        (int) (now / 14L),
                        travel
                );

        graphics.fill(
                sweepX,
                31,
                Math.min(sweepX + 13, lineRight),
                32,
                0x8CA8C77B
        );
    }
}