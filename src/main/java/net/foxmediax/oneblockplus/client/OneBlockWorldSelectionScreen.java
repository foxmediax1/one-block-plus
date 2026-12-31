package net.foxmediax.oneblockplus.client;

import net.foxmediax.oneblockplus.mixin.SelectWorldScreenAccessor;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class OneBlockWorldSelectionScreen extends SelectWorldScreen {

    private static final int MARGIN = 18;

    private static final int HEADER_Y = 14;
    private static final int HEADER_HEIGHT = 56;

    private static final int PANEL_Y = 78;

    private static final int FOOTER_PANEL_HEIGHT = 70;
    private static final int FOOTER_BOTTOM_MARGIN = 8;

    public OneBlockWorldSelectionScreen(Screen parent) {
        super(parent);
    }

    /*
     * Первоначальное создание стандартных элементов Minecraft.
     */
    @Override
    protected void init() {
        super.init();
        oneblockplus$layoutElements();
    }

    /*
     * Повторная расстановка элементов при изменении
     * размера окна или GUI Scale.
     */
    @Override
    protected void repositionElements() {
        super.repositionElements();
        oneblockplus$layoutElements();
    }

    /*
     * ==============================================
     * РАСПОЛОЖЕНИЕ СТАНДАРТНЫХ ЭЛЕМЕНТОВ
     * ==============================================
     */

    private void oneblockplus$layoutElements() {

        SelectWorldScreenAccessor accessor =
                (SelectWorldScreenAccessor) (Object) this;

        int footerTop = oneblockplus$getFooterTop();

        int panelBottom =
                footerTop - 10;

        /*
         * Поле поиска.
         *
         * Теперь оно располагается точно по центру
         * верхней панели.
         */
        EditBox searchBox =
                accessor.oneblockplus$getSearchBox();

        if (searchBox != null) {

            int searchWidth =
                    Math.min(
                            260,
                            Math.max(
                                    120,
                                    width - MARGIN * 2 - 260
                            )
                    );

            int searchHeight =
                    20;

            int searchX =
                    (width - searchWidth) / 2;

            int searchY =
                    HEADER_Y
                            + (HEADER_HEIGHT - searchHeight) / 2;

            searchBox.setRectangle(
                    searchWidth,
                    searchHeight,
                    searchX,
                    searchY
            );
        }

        /*
         * Список сохранённых миров.
         *
         * Освобождаем ему отдельную область между
         * заголовком панели и нижними кнопками.
         */
        WorldSelectionList list =
                accessor.oneblockplus$getWorldList();

        if (list != null) {

            int listX =
                    MARGIN + 14;

            int listY =
                    PANEL_Y + 29;

            int listWidth =
                    Math.max(
                            160,
                            width - MARGIN * 2 - 28
                    );

            int listBottom =
                    Math.max(
                            listY + 64,
                            panelBottom - 5
                    );

            int listHeight =
                    Math.max(
                            64,
                            listBottom - listY
                    );

            list.setRectangle(
                    listWidth,
                    listHeight,
                    listX,
                    listY
            );
        }

        /*
         * Кнопки оригинального SelectWorldScreen.
         *
         * Сами обработчики нажатий не меняются.
         * Меняется только положение кнопок.
         */
        oneblockplus$layoutButtons();
    }

    private int oneblockplus$getFooterTop() {

        return Math.max(
                PANEL_Y + 110,
                height - FOOTER_PANEL_HEIGHT - FOOTER_BOTTOM_MARGIN
        );
    }

    private void oneblockplus$layoutButtons() {

        List<Button> buttons =
                new ArrayList<>();

        for (GuiEventListener child : children()) {

            if (child instanceof Button button) {
                buttons.add(button);
            }
        }

        if (buttons.size() < 2) {
            return;
        }

        /*
         * Сортируем кнопки по исходному расположению.
         *
         * В стандартном экране Minecraft первые две
         * кнопки находятся в верхнем ряду, остальные —
         * в нижнем.
         */
        buttons.sort(
                Comparator
                        .comparingInt(Button::getY)
                        .thenComparingInt(Button::getX)
        );

        int topRowCount =
                Math.min(
                        2,
                        Math.max(1, buttons.size() - 4)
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

        /*
         * Верхний ряд:
         * Играть в выбранном мире / Создать новый мир.
         */
        int topRowY =
                Math.max(8, height - 66);

        oneblockplus$layoutButtonRow(
                topRow,
                topRowY,
                12
        );

        /*
         * Нижний ряд:
         * Настроить / Удалить / Пересоздать / Назад.
         */
        int bottomRowY =
                Math.max(8, height - 38);

        oneblockplus$layoutButtonRow(
                bottomRow,
                bottomRowY,
                8
        );
    }

    private void oneblockplus$layoutButtonRow(
            List<Button> buttons,
            int y,
            int gap
    ) {

        if (buttons.isEmpty()) {
            return;
        }

        int totalWidth = 0;

        for (Button button : buttons) {

            totalWidth +=
                    button.getWidth();
        }

        totalWidth +=
                Math.max(
                        0,
                        buttons.size() - 1
                ) * gap;

        int x =
                Math.max(
                        MARGIN,
                        (width - totalWidth) / 2
                );

        for (Button button : buttons) {

            button.setX(x);
            button.setY(y);

            x +=
                    button.getWidth()
                            + gap;
        }
    }

    /*
     * ==============================================
     * ОТРИСОВКА
     * ==============================================
     */

    @Override
    public void extractBackground(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        OneBlockMenuBackground.render(
                this,
                graphics,
                OneBlockMenuBackground.Scene.VILLAGE
        );

        /*
         * Общая цветовая тонировка фона.
         */
        graphics.fill(
                0,
                0,
                width,
                height,
                0x60061009
        );

        /*
         * ==========================================
         * ВЕРХНЯЯ ПАНЕЛЬ
         * ==========================================
         */

        graphics.fill(
                MARGIN,
                HEADER_Y,
                width - MARGIN,
                HEADER_Y + HEADER_HEIGHT,
                0xE50A160F
        );

        graphics.outline(
                MARGIN,
                HEADER_Y,
                width - MARGIN * 2,
                HEADER_HEIGHT,
                0xFF627F48
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                MARGIN,
                HEADER_Y,
                width - MARGIN * 2,
                HEADER_HEIGHT
        );

        /*
         * Логотип.
         */
        OneBlockMenuPainter.drawPixelLogo(
                graphics,
                MARGIN + 16,
                HEADER_Y + 18,
                6
        );

        /*
         * Заголовок раздела.
         */
        graphics.text(
                font,
                Component.literal("МИРЫ"),
                MARGIN + 48,
                HEADER_Y + 13,
                0xFFE8EFD9,
                true
        );

        graphics.text(
                font,
                Component.literal("Архив сохранений One Block+"),
                MARGIN + 48,
                HEADER_Y + 29,
                0xFFA4B98A,
                false
        );

        /*
         * Название проекта справа.
         */
        String edition =
                "ONE BLOCK+";

        graphics.text(
                font,
                Component.literal(edition),
                width - MARGIN - 18 - font.width(edition),
                HEADER_Y + 23,
                0xFF829B68,
                true
        );

        /*
         * ==========================================
         * ЦЕНТРАЛЬНАЯ ПАНЕЛЬ
         * ==========================================
         */

        int panelWidth =
                Math.max(
                        1,
                        width - MARGIN * 2
                );

        int footerTop =
                oneblockplus$getFooterTop();

        int panelBottom =
                footerTop - 10;

        int panelHeight =
                Math.max(
                        78,
                        panelBottom - PANEL_Y
                );

        graphics.fill(
                MARGIN,
                PANEL_Y,
                width - MARGIN,
                PANEL_Y + panelHeight,
                0xB907120B
        );

        graphics.outline(
                MARGIN,
                PANEL_Y,
                panelWidth,
                panelHeight,
                0x925E7945
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                MARGIN,
                PANEL_Y,
                panelWidth,
                panelHeight
        );

        /*
         * Заголовок списка.
         */
        graphics.text(
                font,
                Component.literal("СОХРАНЁННЫЕ МИРЫ"),
                MARGIN + 16,
                PANEL_Y + 7,
                0xFFB9CC9D,
                true
        );

        /*
         * Разделительная линия.
         */
        int dividerY =
                PANEL_Y + 23;

        graphics.fill(
                MARGIN + 14,
                dividerY,
                width - MARGIN - 14,
                dividerY + 1,
                0x805B7544
        );

        /*
         * Движущийся световой акцент.
         */
        long now =
                OneBlockUiAnimations.nowMillis();

        int lineTravel =
                Math.max(
                        1,
                        panelWidth - 28
                );

        int lineX =
                MARGIN + 14
                        + Math.floorMod(
                        (int) (now / 12L),
                        lineTravel
                );

        graphics.fill(
                lineX,
                dividerY,
                Math.min(
                        lineX + 22,
                        width - MARGIN - 14
                ),
                dividerY + 1,
                0xB4B6D38A
        );

        /*
         * ==========================================
         * НИЖНЯЯ ПАНЕЛЬ КНОПОК
         * ==========================================
         */

        int footerY =
                footerTop;

        int footerBottom =
                height - FOOTER_BOTTOM_MARGIN;

        int footerHeight =
                Math.max(
                        1,
                        footerBottom - footerY
                );

        graphics.fill(
                MARGIN,
                footerY,
                width - MARGIN,
                footerBottom,
                0xE50A160F
        );

        graphics.outline(
                MARGIN,
                footerY,
                panelWidth,
                footerHeight,
                0xFF627F48
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                MARGIN,
                footerY,
                panelWidth,
                footerHeight
        );

        /*
         * Подпись слева в нижней панели.
         */
        graphics.text(
                font,
                Component.literal("ВЫБЕРИ МИР И ПРОДОЛЖИ"),
                MARGIN + 14,
                height - 18,
                0xFF9BAA86,
                false
        );
    }
}