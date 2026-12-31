package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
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

    /*
     * ==============================================
     * ПРОВЕРКА ТЕКУЩЕГО ЭКРАНА
     * ==============================================
     */

    public static boolean isThemedScreen(
            Screen screen
    ) {

        if (screen == null) {
            return false;
        }

        String name =
                screen.getClass().getSimpleName();

        if (CORE_SCREENS.contains(name)) {
            return true;
        }

        /*
         * Поддерживаем и дополнительные экраны настроек,
         * если в будущем их добавит Minecraft или мод.
         */
        return name.endsWith("OptionsScreen")
                || name.endsWith("SettingsScreen")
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
                        || name.endsWith("SettingsScreen")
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

        /*
         * Компактная полупрозрачная панель.
         */
        graphics.fill(
                8,
                6,
                panelRight,
                29,
                COLOR_PANEL
        );

        /*
         * Левая зелёная полоса.
         */
        graphics.fill(
                8,
                6,
                10,
                29,
                COLOR_ACCENT
        );

        /*
         * Нижняя граница.
         */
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

        /*
         * Название проекта.
         */
        graphics.text(
                minecraft.font,
                Component.literal("ONE BLOCK+"),
                34,
                9,
                COLOR_TEXT,
                true
        );

        /*
         * Текущий раздел.
         */
        graphics.text(
                minecraft.font,
                Component.literal(
                        getSection(screen)
                ),
                34,
                19,
                COLOR_SUBTITLE,
                false
        );

        /*
         * Тонкая линия под верхней областью.
         */
        int lineRight =
                Math.max(
                        8,
                        screenWidth - 8
                );

        graphics.fill(
                8,
                31,
                lineRight,
                32,
                0x384F693D
        );
    }

    /*
     * ==============================================
     * СТИЛЬ КНОПОК И ВИДЖЕТОВ
     * ==============================================
     */

    public static void renderWidgetFrame(
            AbstractWidget widget,
            GuiGraphicsExtractor graphics
    ) {

        Screen screen =
                Minecraft.getInstance().screen;

        if (!isThemedScreen(screen)) {
            return;
        }

        if (!widget.visible) {
            return;
        }

        int x = widget.getX();
        int y = widget.getY();

        int width = widget.getWidth();
        int height = widget.getHeight();

        if (width < 24 || height < 14) {
            return;
        }

        boolean highlighted =
                widget.isHoveredOrFocused();

        boolean active =
                widget.isActive();

        int borderColor;

        int accentColor;

        if (!active) {

            borderColor = 0xFF46513B;
            accentColor = 0xFF46513B;

        } else if (highlighted) {

            borderColor = 0xFFB0D184;
            accentColor = 0xFFD0E8A6;

        } else {

            borderColor = 0xFF687F4E;
            accentColor = 0xFF849F61;
        }

        int right = x + width;
        int bottom = y + height;

        /*
         * Верхняя граница.
         */
        graphics.fill(
                x - 1,
                y - 1,
                right + 1,
                y,
                borderColor
        );

        /*
         * Нижняя граница.
         */
        graphics.fill(
                x - 1,
                bottom,
                right + 1,
                bottom + 1,
                borderColor
        );

        /*
         * Левая граница.
         */
        graphics.fill(
                x - 1,
                y,
                x,
                bottom,
                borderColor
        );

        /*
         * Правая граница.
         */
        graphics.fill(
                right,
                y,
                right + 1,
                bottom,
                borderColor
        );

        /*
         * Маленький пиксельный акцент
         * в левом верхнем углу.
         */
        graphics.fill(
                x - 1,
                y - 1,
                Math.min(
                        x + 5,
                        right
                ),
                y + 1,
                accentColor
        );

        /*
         * При наведении добавляем тонкую
         * светлую линию внизу.
         */
        if (highlighted && active) {

            graphics.fill(
                    x + 3,
                    bottom,
                    right - 3,
                    bottom + 1,
                    0xFFD0E8A6
            );
        }
    }
}