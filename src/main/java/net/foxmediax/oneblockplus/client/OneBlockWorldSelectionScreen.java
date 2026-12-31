package net.foxmediax.oneblockplus.client;

import net.foxmediax.oneblockplus.mixin.OneBlockWorldSelectionTitleMixin;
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

    private static final int FOOTER_BOTTOM_MARGIN = 8;

    private static final int FOOTER_HORIZONTAL_PADDING = 16;
    private static final int FOOTER_VERTICAL_PADDING = 10;

    public OneBlockWorldSelectionScreen(Screen parent) {
        super(parent);

        ((OneBlockWorldSelectionTitleMixin) (Object) this)
                .oneblockplus$setTitle(Component.empty());
    }

    /*
     * ==============================================
     * ИНИЦИАЛИЗАЦИЯ
     * ==============================================
     */

    @Override
    protected void init() {
        super.init();
        oneblockplus$layoutElements();
    }

    @Override
    protected void repositionElements() {
        super.repositionElements();
        oneblockplus$layoutElements();
    }

    /*
     * ==============================================
     * РАСПОЛОЖЕНИЕ ЭЛЕМЕНТОВ
     * ==============================================
     */

    private void oneblockplus$layoutElements() {

        SelectWorldScreenAccessor accessor =
                (SelectWorldScreenAccessor) (Object) this;

        /*
         * Убираем стандартное поле поиска.
         *
         * Сам объект оставляем, чтобы не нарушать
         * внутреннюю работу SelectWorldScreen.
         */
        EditBox searchBox =
                accessor.oneblockplus$getSearchBox();

        if (searchBox != null) {
            searchBox.visible = false;
            searchBox.active = false;
            searchBox.setFocused(false);
        }

        /*
         * Сначала расставляем кнопки.
         * Затем вычисляем точные границы рамки.
         */
        oneblockplus$layoutButtons();

        int[] footerBounds =
                oneblockplus$getFooterBounds();

        int panelBottom =
                footerBounds[1] - 10;

        /*
         * ==========================================
         * СПИСОК МИРОВ
         * ==========================================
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
    }

    /*
     * ==============================================
     * РАСПОЛОЖЕНИЕ КНОПОК
     * ==============================================
     */

    private List<Button> oneblockplus$getActionButtons() {

        List<Button> buttons =
                new ArrayList<>();

        for (GuiEventListener child : children()) {

            if (child instanceof Button button) {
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

    private void oneblockplus$layoutButtons() {

        List<Button> buttons =
                oneblockplus$getActionButtons();

        if (buttons.size() < 2) {
            return;
        }

        int topRowCount =
                Math.min(
                        2,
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

        /*
         * Верхний ряд:
         * Играть / Создать новый мир.
         */
        oneblockplus$layoutButtonRow(
                topRow,
                height - 66,
                12
        );

        /*
         * Нижний ряд:
         * Настроить / Удалить / Пересоздать / Назад.
         */
        oneblockplus$layoutButtonRow(
                bottomRow,
                height - 38,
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
            totalWidth += button.getWidth();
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

            x += button.getWidth() + gap;
        }
    }

    /*
     * ==============================================
     * ГРАНИЦЫ НИЖНЕЙ РАМКИ
     * ==============================================
     */

    private int[] oneblockplus$getFooterBounds() {

        List<Button> buttons =
                oneblockplus$getActionButtons();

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

        /*
         * Находим реальные границы обоих рядов кнопок.
         */
        for (Button button : buttons) {

            left =
                    Math.min(
                            left,
                            button.getX()
                    );

            top =
                    Math.min(
                            top,
                            button.getY()
                    );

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

        /*
         * Добавляем небольшие отступы,
         * чтобы рамка не соприкасалась с кнопками.
         */
        left =
                Math.max(
                        MARGIN,
                        left - FOOTER_HORIZONTAL_PADDING
                );

        right =
                Math.min(
                        width - MARGIN,
                        right + FOOTER_HORIZONTAL_PADDING
                );

        top =
                Math.max(
                        PANEL_Y + 110,
                        top - FOOTER_VERTICAL_PADDING
                );

        bottom =
                Math.min(
                        height - FOOTER_BOTTOM_MARGIN,
                        bottom + FOOTER_VERTICAL_PADDING
                );

        return new int[]{
                left,
                top,
                right,
                bottom
        };
    }

    /*
     * ==============================================
     * ОТРИСОВКА ЭКРАНА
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
         * Общее затемнение.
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
         * Блок земли с травой вместо пиктограммы.
         */
        int logoX =
                MARGIN + 16;

        int logoY =
                HEADER_Y + 14;

        int logoSize =
                28;

        OneBlockMenuPainter.drawVoxelBlock(
                graphics,
                logoX,
                logoY,
                logoSize
        );

        /*
         * Заголовок раздела.
         */
        int textX =
                logoX + logoSize + 12;

        graphics.text(
                font,
                Component.literal("МИРЫ"),
                textX,
                HEADER_Y + 13,
                0xFFE8EFD9,
                true
        );

        graphics.text(
                font,
                Component.literal("Архив сохранений"),
                textX,
                HEADER_Y + 29,
                0xFFA4B98A,
                false
        );

        /*
         * Название проекта справа.
         */
        String edition =
                "";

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

        int[] footerBounds =
                oneblockplus$getFooterBounds();

        int panelBottom =
                footerBounds[1] - 10;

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
                Component.literal("Сохранённые миры:"),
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
         * НИЖНЯЯ РАМКА
         * ==========================================
         */

        int footerLeft =
                footerBounds[0];

        int footerTop =
                footerBounds[1];

        int footerRight =
                footerBounds[2];

        int footerBottom =
                footerBounds[3];

        int footerWidth =
                Math.max(
                        1,
                        footerRight - footerLeft
                );

        int footerHeight =
                Math.max(
                        1,
                        footerBottom - footerTop
                );

        graphics.fill(
                footerLeft,
                footerTop,
                footerRight,
                footerBottom,
                0xE50A160F
        );

        graphics.outline(
                footerLeft,
                footerTop,
                footerWidth,
                footerHeight,
                0xFF627F48
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                footerLeft,
                footerTop,
                footerWidth,
                footerHeight
        );
    }
}