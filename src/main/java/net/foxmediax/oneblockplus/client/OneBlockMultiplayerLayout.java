package net.foxmediax.oneblockplus.client;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class OneBlockMultiplayerLayout {

    public static final int MARGIN = 18;
    public static final int HEADER_Y = 14;
    public static final int HEADER_HEIGHT = 56;
    public static final int PANEL_Y = 78;

    private static final int FOOTER_PADDING_X = 16;
    private static final int FOOTER_PADDING_Y = 9;
    private static final int FOOTER_BOTTOM_MARGIN = 8;

    private OneBlockMultiplayerLayout() {
    }

    public static void layout(
            Screen screen,
            int width,
            int height,
            ServerSelectionList serverList
    ) {

        List<Button> buttons =
                getActionButtons(screen, height);

        layoutButtons(
                buttons,
                width,
                height
        );

        int[] footer =
                getFooterBounds(screen, width, height);

        if (serverList == null) {
            return;
        }

        int listX =
                MARGIN + 14;

        int listY =
                PANEL_Y + 31;

        int listWidth =
                Math.max(
                        120,
                        width - MARGIN * 2 - 28
                );

        int panelBottom =
                Math.max(
                        PANEL_Y + 82,
                        footer[1] - 10
                );

        int listBottom =
                panelBottom - 7;

        int listHeight =
                Math.max(
                        64,
                        listBottom - listY
                );

        serverList.setRectangle(
                listWidth,
                listHeight,
                listX,
                listY
        );
    }

    public static List<Button> getActionButtons(
            Screen screen,
            int height
    ) {

        List<Button> buttons =
                new ArrayList<>();

        for (GuiEventListener child : screen.children()) {

            if (child instanceof Button button
                    && button.visible
                    && button.getY() >= height / 2) {

                buttons.add(button);
            }
        }

        buttons.sort(
                Comparator
                        .comparingInt(Button::getY)
                        .thenComparingInt(Button::getX)
        );

        return buttons;
    }

    private static void layoutButtons(
            List<Button> buttons,
            int width,
            int height
    ) {

        if (buttons.isEmpty()) {
            return;
        }

        /*
         * Сохраняем исходную последовательность действий.
         *
         * Первый ряд:
         * Подключиться / По адресу / Добавить.
         *
         * Второй ряд:
         * Настроить / Удалить / Обновить / Назад.
         */
        int topRowCount =
                Math.min(
                        3,
                        Math.max(
                                1,
                                buttons.size() - 4
                        )
                );

        List<Button> topRow =
                buttons.subList(
                        0,
                        topRowCount
                );

        List<Button> bottomRow =
                buttons.subList(
                        topRowCount,
                        buttons.size()
                );

        layoutButtonRow(
                topRow,
                width,
                Math.max(8, height - 68),
                10
        );

        layoutButtonRow(
                bottomRow,
                width,
                Math.max(8, height - 40),
                8
        );
    }

    private static void layoutButtonRow(
            List<Button> buttons,
            int screenWidth,
            int y,
            int preferredGap
    ) {

        if (buttons.isEmpty()) {
            return;
        }

        int buttonsWidth = 0;

        for (Button button : buttons) {
            buttonsWidth += button.getWidth();
        }

        int availableWidth =
                Math.max(
                        1,
                        screenWidth - MARGIN * 2
                );

        int gap = 0;

        if (buttons.size() > 1) {

            gap = Math.min(
                    preferredGap,
                    Math.max(
                            2,
                            (availableWidth - buttonsWidth)
                                    / (buttons.size() - 1)
                    )
            );
        }

        int totalWidth =
                buttonsWidth
                        + Math.max(0, buttons.size() - 1) * gap;

        int x =
                Math.max(
                        MARGIN,
                        (screenWidth - totalWidth) / 2
                );

        for (Button button : buttons) {

            button.setX(x);
            button.setY(y);

            x += button.getWidth() + gap;
        }
    }

    public static int[] getFooterBounds(
            Screen screen,
            int width,
            int height
    ) {

        List<Button> buttons =
                getActionButtons(screen, height);

        if (buttons.isEmpty()) {

            return new int[]{
                    MARGIN,
                    height - 78,
                    width - MARGIN,
                    height - FOOTER_BOTTOM_MARGIN
            };
        }

        int left = width;
        int top = height;
        int right = 0;
        int bottom = 0;

        for (Button button : buttons) {

            left =
                    Math.min(left, button.getX());

            top =
                    Math.min(top, button.getY());

            right =
                    Math.max(
                            right,
                            button.getX() + button.getWidth()
                    );

            bottom =
                    Math.max(
                            bottom,
                            button.getY() + button.getHeight()
                    );
        }

        left =
                Math.max(
                        MARGIN,
                        left - FOOTER_PADDING_X
                );

        right =
                Math.min(
                        width - MARGIN,
                        right + FOOTER_PADDING_X
                );

        top =
                Math.max(
                        PANEL_Y + 90,
                        top - FOOTER_PADDING_Y
                );

        bottom =
                Math.min(
                        height - FOOTER_BOTTOM_MARGIN,
                        bottom + FOOTER_PADDING_Y
                );

        return new int[]{
                left,
                top,
                right,
                bottom
        };
    }
}