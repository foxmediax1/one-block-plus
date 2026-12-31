package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Set;

public final class OneBlockMenuPainter {

    private static final Set<String> PAGE_SCREENS = Set.of(
            "EditWorldScreen",
            "OptimizeWorldScreen",
            "JoinMultiplayerScreen",
            "MultiplayerScreen",
            "DirectJoinServerScreen",
            "ManageServerScreen",
            "EditServerScreen",
            "VideoSettingsScreen",
            "SoundOptionsScreen",
            "KeyBindsScreen",
            "LanguageSelectScreen",
            "AccessibilityOptionsScreen",
            "ChatOptionsScreen",
            "MouseSettingsScreen",
            "SkinCustomizationScreen",
            "PackSelectionScreen",
            "TelemetryInfoScreen",
            "WorldOptionsScreen"
    );

    private static final Set<String> WIDGET_SCREENS = Set.of(
            "CreateWorldScreen",
            "SelectWorldScreen",
            "OneBlockWorldSelectionScreen"
    );

    private static final int PANEL = 0xE50A130B;
    private static final int BORDER = 0xFF627F48;
    private static final int BORDER_LIGHT = 0xFF9AB875;
    private static final int TEXT = 0xFFE7EEDB;
    private static final int MUTED = 0xFF9BAB84;

    private OneBlockMenuPainter() {
    }

    public static boolean shouldStyleVanillaPage(Screen screen) {

        return screen != null
                && PAGE_SCREENS.contains(
                screen.getClass().getSimpleName()
        );
    }

    public static boolean shouldStyleVanillaWidgets(Screen screen) {

        if (screen == null) {
            return false;
        }

        String name =
                screen.getClass().getSimpleName();

        return PAGE_SCREENS.contains(name)
                || WIDGET_SCREENS.contains(name);
    }

    /*
     * ==============================================
     * СТАНДАРТНЫЕ СТРАНИЦЫ
     * ==============================================
     */

    public static void drawPageChrome(
            Screen screen,
            GuiGraphicsExtractor graphics
    ) {

        if (screen == null) {
            return;
        }

        Minecraft minecraft =
                Minecraft.getInstance();

        int width =
                minecraft.getWindow().getGuiScaledWidth();

        int height =
                minecraft.getWindow().getGuiScaledHeight();

        int panelWidth =
                Math.min(
                        194,
                        Math.max(120, width - 16)
                );

        long now =
                OneBlockUiAnimations.nowMillis();

        float pulse =
                (float) (
                        0.5
                                + 0.5 * Math.sin(now / 630.0)
                );

        int accent =
                OneBlockUiAnimations.blend(
                        0xFF8EAC65,
                        0xFFD3EAA8,
                        pulse * 0.45F
                );

        graphics.fill(
                8,
                7,
                8 + panelWidth,
                32,
                PANEL
        );

        graphics.outline(
                8,
                7,
                panelWidth,
                25,
                BORDER
        );

        graphics.fill(
                8,
                7,
                10,
                32,
                accent
        );

        drawPixelLogo(
                graphics,
                17,
                12,
                4
        );

        graphics.text(
                minecraft.font,
                Component.literal("ONE BLOCK+"),
                38,
                10,
                TEXT,
                true
        );

        graphics.text(
                minecraft.font,
                getSection(screen),
                38,
                21,
                MUTED,
                false
        );

        drawFooter(
                graphics,
                width,
                height,
                Component.translatable("one-block-plus.ui.footer")
        );
    }

    public static void drawCreateWorldChrome(
            Screen screen,
            GuiGraphicsExtractor graphics
    ) {

        drawPageChrome(
                screen,
                graphics
        );
    }

    /*
     * ==============================================
     * ЭКРАН ВЫБОРА МИРОВ
     * ==============================================
     */

    public static void drawWorldSelectionChrome(
            GuiGraphicsExtractor graphics
    ) {

        Minecraft minecraft =
                Minecraft.getInstance();

        int width =
                minecraft.getWindow().getGuiScaledWidth();

        int height =
                minecraft.getWindow().getGuiScaledHeight();

        int headerWidth =
                Math.min(
                        210,
                        Math.max(120, width - 16)
                );

        graphics.fill(
                8,
                7,
                8 + headerWidth,
                34,
                PANEL
        );

        graphics.outline(
                8,
                7,
                headerWidth,
                27,
                BORDER
        );

        drawPixelLogo(
                graphics,
                17,
                12,
                4
        );

        graphics.text(
                minecraft.font,
                Component.literal("ONE BLOCK+"),
                38,
                10,
                TEXT,
                true
        );

        graphics.text(
                minecraft.font,
                Component.translatable("one-block-plus.ui.world_archive"),
                38,
                21,
                MUTED,
                false
        );

        drawFooter(
                graphics,
                width,
                height,
                Component.translatable("one-block-plus.ui.world_archive_hint")
        );
    }

    private static void drawFooter(
            GuiGraphicsExtractor graphics,
            int width,
            int height,
            Component message
    ) {

        if (width <= 16 || height <= 8) {
            return;
        }

        int footerY =
                Math.max(2, height - 23);

        graphics.fill(
                8,
                footerY,
                width - 8,
                footerY + 1,
                0x765E7945
        );

        int travel =
                Math.max(1, width - 16);

        int accentX =
                8 + Math.floorMod(
                        (int) (OneBlockUiAnimations.nowMillis() / 12L),
                        travel
                );

        graphics.fill(
                accentX,
                footerY,
                Math.min(accentX + 11, width - 8),
                footerY + 1,
                0xB49EBF72
        );

        graphics.text(
                Minecraft.getInstance().font,
                message,
                10,
                Math.min(height - 9, footerY + 8),
                0xFF9BAA86,
                false
        );
    }

    private static Component getSection(Screen screen) {

        String name =
                screen.getClass().getSimpleName();

        return switch (name) {

            case "CreateWorldScreen" ->
                    Component.translatable("one-block-plus.ui.create_world");

            case "EditWorldScreen", "WorldOptionsScreen" ->
                    Component.translatable("one-block-plus.ui.world_settings");

            case "OptimizeWorldScreen" ->
                    Component.translatable("one-block-plus.ui.world_optimization");

            case "JoinMultiplayerScreen",
                 "MultiplayerScreen",
                 "DirectJoinServerScreen",
                 "ManageServerScreen",
                 "EditServerScreen" ->
                    Component.translatable("one-block-plus.ui.multiplayer");

            default ->
                    Component.translatable("one-block-plus.ui.settings");
        };
    }

    /*
     * ==============================================
     * ЛОГОТИП И ПИКСЕЛЬНЫЕ БЛОКИ
     * ==============================================
     */

    public static void drawPixelLogo(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int unit
    ) {

        graphics.fill(
                x,
                y,
                x + unit,
                y + unit,
                0xFFA8C87C
        );

        graphics.fill(
                x + unit + 2,
                y,
                x + unit * 2 + 2,
                y + unit,
                0xFF72964F
        );

        graphics.fill(
                x,
                y + unit + 2,
                x + unit,
                y + unit * 2 + 2,
                0xFF72964F
        );

        graphics.fill(
                x + unit + 2,
                y + unit + 2,
                x + unit * 2 + 2,
                y + unit * 2 + 2,
                0xFFD0E4A4
        );
    }

    public static void drawVoxelBlock(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int size
    ) {

        int grassHeight =
                Math.max(9, size / 4);

        graphics.fill(
                x,
                y,
                x + size,
                y + size,
                0xFF34251B
        );

        graphics.fill(
                x + 2,
                y + 2,
                x + size - 2,
                y + size - 2,
                0xFF755034
        );

        graphics.fill(
                x + 2,
                y + 2,
                x + size - 2,
                y + grassHeight,
                0xFF8AAA55
        );

        graphics.fill(
                x + 2,
                y + grassHeight,
                x + size - 2,
                y + grassHeight + 4,
                0xFF526F36
        );

        graphics.fill(
                x + size / 5,
                y + 4,
                x + size / 5 + 5,
                y + 7,
                0xFFB2CE73
        );

        graphics.fill(
                x + size / 2,
                y + 3,
                x + size / 2 + 7,
                y + 6,
                0xFFA1C46B
        );

        graphics.fill(
                x + size - 17,
                y + 7,
                x + size - 8,
                y + 10,
                0xFFB1D37B
        );

        int lineOne =
                y + grassHeight + size / 4;

        int lineTwo =
                y + grassHeight + size / 2;

        graphics.fill(
                x + 3,
                lineOne,
                x + size - 3,
                lineOne + 2,
                0xFF60412C
        );

        graphics.fill(
                x + 3,
                lineTwo,
                x + size - 3,
                lineTwo + 2,
                0xFF60412C
        );

        graphics.outline(
                x,
                y,
                size,
                size,
                0xFF1E2B18
        );

        graphics.outline(
                x + 1,
                y + 1,
                size - 2,
                size - 2,
                0xFF9CB76C
        );
    }

    public static void drawPixelCorners(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int width,
            int height
    ) {

        if (width < 8 || height < 8) {
            return;
        }

        long now =
                OneBlockUiAnimations.nowMillis();

        float pulse =
                (float) (
                        0.5
                                + 0.5 * Math.sin(now / 520.0)
                );

        int color =
                OneBlockUiAnimations.blend(
                        BORDER_LIGHT,
                        0xFFD8EBAE,
                        pulse * 0.35F
                );

        int size =
                Math.min(8, Math.min(width / 3, height / 3));

        graphics.fill(
                x,
                y,
                x + size,
                y + 2,
                color
        );

        graphics.fill(
                x,
                y,
                x + 2,
                y + size,
                color
        );

        graphics.fill(
                x + width - size,
                y,
                x + width,
                y + 2,
                color
        );

        graphics.fill(
                x + width - 2,
                y,
                x + width,
                y + size,
                color
        );

        graphics.fill(
                x,
                y + height - 2,
                x + size,
                y + height,
                color
        );

        graphics.fill(
                x,
                y + height - size,
                x + 2,
                y + height,
                color
        );

        graphics.fill(
                x + width - size,
                y + height - 2,
                x + width,
                y + height,
                color
        );

        graphics.fill(
                x + width - 2,
                y + height - size,
                x + width,
                y + height,
                color
        );
    }

    /*
     * ==============================================
     * АНИМАЦИЯ СТАНДАРТНЫХ ВИДЖЕТОВ
     * ==============================================
     */

    public static void renderWidgetFrame(
            AbstractWidget widget,
            GuiGraphicsExtractor graphics
    ) {

        Screen screen =
                Minecraft.getInstance().screen;

        if (!shouldStyleVanillaWidgets(screen)
                || !widget.visible) {
            return;
        }

        int x =
                widget.getX();

        int y =
                widget.getY();

        int right =
                x + widget.getWidth();

        int bottom =
                y + widget.getHeight();

        if (widget.getWidth() < 24
                || widget.getHeight() < 14) {
            return;
        }

        boolean highlighted =
                widget.isHoveredOrFocused();

        boolean active =
                widget.isActive();

        long now =
                OneBlockUiAnimations.nowMillis();

        float pulse =
                highlighted
                        ? (float) (
                        0.5
                                + 0.5 * Math.sin(now / 135.0)
                )
                        : 0.0F;

        int border;
        int accent;

        if (!active) {

            border = 0xFF3C4934;
            accent = 0xFF45543A;

        } else if (highlighted) {

            border =
                    OneBlockUiAnimations.blend(
                            0xFF789557,
                            0xFFD5EBA9,
                            pulse
                    );

            accent =
                    OneBlockUiAnimations.blend(
                            0xFF91B568,
                            0xFFE1F4B8,
                            pulse
                    );

        } else {

            border = 0xFF526B3C;
            accent = 0xFF789956;
        }

        graphics.fill(
                x - 1,
                y - 1,
                right + 1,
                y,
                border
        );

        graphics.fill(
                x - 1,
                bottom,
                right + 1,
                bottom + 1,
                border
        );

        graphics.fill(
                x - 1,
                y,
                x,
                bottom,
                border
        );

        graphics.fill(
                right,
                y,
                right + 1,
                bottom,
                border
        );

        graphics.fill(
                x - 1,
                y - 1,
                Math.min(x + 5, right),
                y + 1,
                accent
        );

        if (highlighted && active) {

            int travel =
                    Math.max(1, widget.getWidth() - 8);

            int sweepX =
                    x + 4
                            + Math.floorMod(
                            (int) (now / 8L),
                            travel
                    );

            graphics.fill(
                    x + 3,
                    bottom,
                    right - 3,
                    bottom + 1,
                    0x795E7945
            );

            graphics.fill(
                    sweepX,
                    bottom,
                    Math.min(sweepX + 12, right - 3),
                    bottom + 1,
                    accent
            );
        }
    }
}