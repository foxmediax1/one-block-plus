package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;

public final class OneBlockCreateWorldRenderer {

    private static final int PANEL_TOP = 40;
    private static final int PANEL_MARGIN = 14;

    private static final int COLOR_PANEL = 0xE50A160F;
    private static final int COLOR_BORDER = 0xFF627F48;
    private static final int COLOR_ACCENT = 0xFF91B568;
    private static final int COLOR_TEXT = 0xFFE8EFD9;
    private static final int COLOR_MUTED = 0xFFA4B98A;

    private OneBlockCreateWorldRenderer() {
    }

    /*
     * ==============================================
     * ОСНОВНЫЕ ПАНЕЛИ
     * ==============================================
     */

    public static void renderMenuBackground(
            CreateWorldScreen screen,
            GuiGraphicsExtractor graphics
    ) {

        Minecraft minecraft =
                Minecraft.getInstance();

        int width =
                minecraft.getWindow().getGuiScaledWidth();

        int height =
                minecraft.getWindow().getGuiScaledHeight();

        if (width <= 0 || height <= 0) {
            return;
        }

        /*
         * Сначала определяем реальные координаты
         * нижних кнопок создания и отмены.
         */
        int[] footer =
                findFooterBounds(screen, width, height);

        /*
         * ==========================================
         * ЦЕНТРАЛЬНАЯ КАРТОЧКА
         * ==========================================
         */

        int panelWidth =
                Math.min(
                        460,
                        Math.max(180, width - 28)
                );

        int panelX =
                (width - panelWidth) / 2;

        int panelY =
                Math.min(
                        PANEL_TOP,
                        Math.max(12, height / 10)
                );

        int panelBottom =
                Math.min(
                        height - 12,
                        footer[1] - 10
                );

        panelBottom =
                Math.max(
                        panelY + 120,
                        panelBottom
                );

        int panelHeight =
                panelBottom - panelY;

        graphics.fill(
                panelX + 2,
                panelY + 3,
                panelX + panelWidth + 2,
                panelBottom + 3,
                0x55000000
        );

        graphics.fill(
                panelX,
                panelY,
                panelX + panelWidth,
                panelBottom,
                COLOR_PANEL
        );

        graphics.outline(
                panelX,
                panelY,
                panelWidth,
                panelHeight,
                COLOR_BORDER
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                panelX,
                panelY,
                panelWidth,
                panelHeight
        );

        /*
         * Внутренняя боковая подсветка.
         */
        graphics.fill(
                panelX + 1,
                panelY + 9,
                panelX + 3,
                panelBottom - 9,
                0xFF536F3C
        );

        /*
         * ==========================================
         * ЗАГОЛОВОК КАРТОЧКИ
         * ==========================================
         */

        OneBlockMenuPainter.drawPixelLogo(
                graphics,
                panelX + PANEL_MARGIN,
                panelY + 10,
                4
        );

        int titleX =
                panelX + PANEL_MARGIN + 22;

        graphics.text(
                minecraft.font,
                Component.literal("СОЗДАНИЕ МИРА"),
                titleX,
                panelY + 8,
                COLOR_TEXT,
                true
        );

        graphics.text(
                minecraft.font,
                Component.literal("Настрой параметры нового приключения"),
                titleX,
                panelY + 20,
                COLOR_MUTED,
                false
        );

        /*
         * Разделитель между заголовком и содержимым.
         */
        int dividerY =
                panelY + 35;

        int dividerLeft =
                panelX + PANEL_MARGIN;

        int dividerRight =
                panelX + panelWidth - PANEL_MARGIN;

        graphics.fill(
                dividerLeft,
                dividerY,
                dividerRight,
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
                        dividerRight - dividerLeft
                );

        int sweepX =
                dividerLeft
                        + Math.floorMod(
                        (int) (now / 13L),
                        lineTravel
                );

        graphics.fill(
                sweepX,
                dividerY,
                Math.min(
                        sweepX + 18,
                        dividerRight
                ),
                dividerY + 1,
                0xB6B6D38A
        );

        /*
         * ==========================================
         * НИЖНЯЯ ПАНЕЛЬ ДЕЙСТВИЙ
         * ==========================================
         */

        drawFooter(
                screen,
                graphics,
                footer
        );
    }

    /*
     * ==============================================
     * НИЖНЯЯ ПАНЕЛЬ
     * ==============================================
     */

    private static void drawFooter(
            CreateWorldScreen screen,
            GuiGraphicsExtractor graphics,
            int[] bounds
    ) {

        int left = bounds[0];
        int top = bounds[1];
        int right = bounds[2];
        int bottom = bounds[3];

        int width =
                Math.max(1, right - left);

        int height =
                Math.max(1, bottom - top);

        graphics.fill(
                left + 2,
                top + 2,
                right + 2,
                bottom + 2,
                0x55000000
        );

        graphics.fill(
                left,
                top,
                right,
                bottom,
                0xE50A160F
        );

        graphics.outline(
                left,
                top,
                width,
                height,
                COLOR_BORDER
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                left,
                top,
                width,
                height
        );

        graphics.fill(
                left + 10,
                top + 1,
                right - 10,
                top + 2,
                0xFF789956
        );
    }

    private static int[] findFooterBounds(
            CreateWorldScreen screen,
            int width,
            int height
    ) {

        int left = width;
        int top = height;
        int right = 0;
        int bottom = 0;

        boolean found = false;

        /*
         * Ищем нижние кнопки по фактическим координатам.
         * Их обработчики и порядок не изменяются.
         */
        for (GuiEventListener child : screen.children()) {

            if (!(child instanceof AbstractButton button)) {
                continue;
            }

            if (!button.visible
                    || button.getY() < height * 0.68F
                    || button.getWidth() < 60) {
                continue;
            }

            found = true;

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

        if (!found) {

            int fallbackWidth =
                    Math.min(330, width - 24);

            int fallbackHeight =
                    42;

            int fallbackX =
                    (width - fallbackWidth) / 2;

            int fallbackY =
                    height - fallbackHeight - 14;

            return new int[]{
                    fallbackX,
                    fallbackY,
                    fallbackX + fallbackWidth,
                    fallbackY + fallbackHeight
            };
        }

        int paddingX = 12;
        int paddingY = 8;

        left =
                Math.max(
                        6,
                        left - paddingX
                );

        top =
                Math.max(
                        6,
                        top - paddingY
                );

        right =
                Math.min(
                        width - 6,
                        right + paddingX
                );

        bottom =
                Math.min(
                        height - 6,
                        bottom + paddingY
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
     * ВКЛАДКИ
     * ==============================================
     */

    public static void renderTabButton(
            TabButton button,
            GuiGraphicsExtractor graphics
    ) {

        if (!button.visible) {
            return;
        }

        Minecraft minecraft =
                Minecraft.getInstance();

        int x = button.getX();
        int y = button.getY();

        int width = button.getWidth();
        int height = button.getHeight();

        float alpha =
                button.getAlpha();

        boolean selected =
                button.isSelected();

        boolean active =
                button.isActive();

        boolean hovered =
                button.isHoveredOrFocused();

        long now =
                OneBlockUiAnimations.nowMillis();

        float pulse =
                hovered
                        ? (float) (
                        0.5D
                                + 0.5D * Math.sin(now / 170.0D)
                )
                        : 0.0F;

        int background =
                selected
                        ? 0xF01B2C18
                        : 0xD90A150D;

        int border =
                selected
                        ? OneBlockUiAnimations.blend(
                        0xFF789956,
                        0xFFD8EBA9,
                        pulse
                )
                        : hovered
                        ? 0xFF91AF6A
                        : 0xFF405438;

        int textColor =
                !active
                        ? 0xFF71806A
                        : selected
                        ? 0xFFE9F4D6
                        : hovered
                        ? 0xFFDCEBC4
                        : 0xFFB7C7A1;

        /*
         * Фон вкладки.
         */
        graphics.fill(
                x + 1,
                y + 2,
                x + width + 1,
                y + height + 2,
                multiplyAlpha(0x70000000, alpha)
        );

        graphics.fill(
                x,
                y,
                x + width,
                y + height,
                multiplyAlpha(background, alpha)
        );

        graphics.outline(
                x,
                y,
                width,
                height,
                multiplyAlpha(border, alpha)
        );

        /*
         * Верхняя полоса.
         */
        graphics.fill(
                x + 3,
                y + 2,
                x + width - 3,
                y + 3,
                multiplyAlpha(
                        selected ? 0xFF9AB875 : 0xFF354A31,
                        alpha
                )
        );

        /*
         * Нижняя линия выбранной вкладки.
         */
        if (selected) {

            graphics.fill(
                    x + 7,
                    y + height - 4,
                    x + width - 7,
                    y + height - 2,
                    multiplyAlpha(
                            OneBlockUiAnimations.blend(
                                    0xFF89A95E,
                                    0xFFD8EBA9,
                                    pulse
                            ),
                            alpha
                    )
            );
        }

        /*
         * Текст вкладки.
         */
        Component message =
                button.getMessage();

        int textWidth =
                minecraft.font.width(message);

        int textX =
                x + (width - textWidth) / 2;

        int textY =
                y + (height - 8) / 2;

        graphics.text(
                minecraft.font,
                message,
                textX,
                textY,
                multiplyAlpha(textColor, alpha),
                true
        );

        /*
         * Небольшой индикатор выбранной вкладки.
         */
        if (selected) {

            graphics.fill(
                    x + 4,
                    y + height / 2 - 2,
                    x + 6,
                    y + height / 2 + 2,
                    multiplyAlpha(0xFFB8D58A, alpha)
            );
        }
    }

    private static int multiplyAlpha(
            int color,
            float alpha
    ) {

        return OneBlockUiAnimations.multiplyAlpha(
                color,
                alpha
        );
    }
}