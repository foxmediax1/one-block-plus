package net.foxmediax.oneblockplus.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Фирменное анимированное оформление окна подтверждения удаления мира.
 *
 * Логика ConfirmScreen не заменяется: класс отвечает только за оформление
 * фона диалога и рамок кнопок.
 */
public final class OneBlockDeleteWorldDialogRenderer {

    private static final Component DELETE_WORLD_TITLE =
            Component.translatable("selectWorld.deleteQuestion");

    private static final int MAX_PANEL_WIDTH = 390;
    private static final int PANEL_HEIGHT = 142;

    private OneBlockDeleteWorldDialogRenderer() {
    }

    /**
     * Возвращает true только для стандартного диалога удаления мира.
     * Сравнение выполняется по translatable-компоненту, поэтому оформление
     * работает независимо от выбранного языка Minecraft.
     */
    public static boolean isDeleteWorldDialog(Screen screen) {

        if (!(screen instanceof ConfirmScreen)) {
            return false;
        }

        return DELETE_WORLD_TITLE.getString().equals(
                screen.getTitle().getString()
        );
    }

    /**
     * Рисует затемнение и анимированную панель под текстом и кнопками.
     * Метод вызывается из Screen.extractBackground, до отрисовки содержимого.
     */
    public static void renderBackground(
            Screen screen,
            GuiGraphicsExtractor graphics
    ) {

        if (!isDeleteWorldDialog(screen)) {
            return;
        }

        int screenWidth = screen.width;
        int screenHeight = screen.height;

        if (screenWidth <= 0 || screenHeight <= 0) {
            return;
        }

        // Полностью заменяем стандартный 3D-фон фирменной сценой One Block+.
        // Вызов выполняется после ванильной отрисовки extractBackground,
        // поэтому непрозрачная пиксельная сцена перекрывает панораму мира.
        OneBlockMenuBackground.render(
                screen,
                graphics,
                OneBlockMenuBackground.Scene.CHERRY_GROVE
        );

        long now = OneBlockUiAnimations.nowMillis();
        float appear = OneBlockUiAnimations.progress(screen);

        int panelWidth = Math.max(
                1,
                Math.min(MAX_PANEL_WIDTH, screenWidth - 24)
        );

        int panelHeight = Math.min(
                PANEL_HEIGHT,
                Math.max(100, screenHeight - 24)
        );

        int panelX = (screenWidth - panelWidth) / 2;
        int baseY = (screenHeight - panelHeight) / 2 + 5;
        int slideOffset = Math.round((1.0F - appear) * 15.0F);
        int panelY = baseY + slideOffset;

        float pulse = (float) (
                0.5D + 0.5D * Math.sin(now / 310.0D)
        );

        int warningAccent = OneBlockUiAnimations.blend(
                0xFFB65345,
                0xFFFFB36B,
                pulse * 0.72F
        );

        int panelBackground = OneBlockUiAnimations.multiplyAlpha(
                0xF007120C,
                appear
        );

        int shadow = OneBlockUiAnimations.multiplyAlpha(
                0xB8000000,
                appear
        );

        int border = OneBlockUiAnimations.multiplyAlpha(
                OneBlockUiAnimations.blend(
                        0xFF754B3E,
                        0xFFD58D66,
                        pulse * 0.55F
                ),
                appear
        );

        // Мягкое затемнение вокруг активного диалога.
        graphics.fill(
                0,
                0,
                screenWidth,
                screenHeight,
                OneBlockUiAnimations.multiplyAlpha(
                        0x3A030805,
                        appear
                )
        );

        // Тень и основная панель.
        graphics.fill(
                panelX + 5,
                panelY + 6,
                panelX + panelWidth + 5,
                panelY + panelHeight + 6,
                shadow
        );

        graphics.fill(
                panelX,
                panelY,
                panelX + panelWidth,
                panelY + panelHeight,
                panelBackground
        );

        graphics.outline(
                panelX,
                panelY,
                panelWidth,
                panelHeight,
                border
        );

        graphics.outline(
                panelX + 3,
                panelY + 3,
                Math.max(1, panelWidth - 6),
                Math.max(1, panelHeight - 6),
                OneBlockUiAnimations.multiplyAlpha(
                        0x665A7550,
                        appear
                )
        );

        // Узкая цветная полоса по верхнему краю.
        graphics.fill(
                panelX + 2,
                panelY + 2,
                panelX + panelWidth - 2,
                panelY + 4,
                OneBlockUiAnimations.multiplyAlpha(
                        warningAccent,
                        appear
                )
        );

        // Пиксельный предупреждающий знак и подпись над основным вопросом.
        drawWarningIcon(
                graphics,
                panelX + 15,
                panelY + 9,
                warningAccent,
                appear
        );

        graphics.text(
                screen.getFont(),
                Component.literal("ПОДТВЕРЖДЕНИЕ УДАЛЕНИЯ"),
                panelX + 39,
                panelY + 13,
                OneBlockUiAnimations.multiplyAlpha(
                        0xFFE7C6A7,
                        appear
                ),
                true
        );

        // Небольшой пульсирующий индикатор справа в заголовке.
        int indicatorAlpha = Math.round(
                150.0F + pulse * 105.0F
        );
        int indicatorColor =
                (indicatorAlpha << 24) | (warningAccent & 0x00FFFFFF);

        graphics.fill(
                panelX + panelWidth - 20,
                panelY + 12,
                panelX + panelWidth - 14,
                panelY + 18,
                OneBlockUiAnimations.multiplyAlpha(
                        indicatorColor,
                        appear
                )
        );

        // Разделитель с проходящим по нему световым импульсом.
        int dividerY = panelY + 29;
        int dividerLeft = panelX + 13;
        int dividerRight = panelX + panelWidth - 13;

        graphics.fill(
                dividerLeft,
                dividerY,
                dividerRight,
                dividerY + 1,
                OneBlockUiAnimations.multiplyAlpha(
                        0x805D473B,
                        appear
                )
        );

        int travel = Math.max(1, dividerRight - dividerLeft - 24);
        int sweepX = dividerLeft + Math.floorMod(
                (int) (now / 9L),
                travel
        );

        graphics.fill(
                sweepX,
                dividerY,
                Math.min(sweepX + 24, dividerRight),
                dividerY + 1,
                OneBlockUiAnimations.multiplyAlpha(
                        warningAccent,
                        appear * 0.9F
                )
        );

        // Пиксельные углы в общей стилистике One Block+.
        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                panelX,
                panelY,
                panelWidth,
                panelHeight
        );

        // Тонкая нижняя кромка мягко проявляется вместе с окном.
        graphics.fill(
                panelX + 12,
                panelY + panelHeight - 4,
                panelX + panelWidth - 12,
                panelY + panelHeight - 3,
                OneBlockUiAnimations.multiplyAlpha(
                        0x8B6D8D50,
                        appear
                )
        );
    }

    /**
     * Отрисовывает отдельные рамки для кнопок подтверждения и отмены.
     * Возвращает true, если текущий экран является диалогом удаления мира,
     * чтобы общий рендерер виджетов не накладывал поверх них другую рамку.
     */
    public static boolean renderButtonFrame(
            AbstractWidget widget,
            Screen screen,
            GuiGraphicsExtractor graphics
    ) {

        if (!isDeleteWorldDialog(screen)) {
            return false;
        }

        if (!(widget instanceof AbstractButton) || !widget.visible) {
            return true;
        }

        int x = widget.getX();
        int y = widget.getY();
        int width = widget.getWidth();
        int height = widget.getHeight();

        if (width < 24 || height < 14) {
            return true;
        }

        boolean destructive =
                x + width / 2 < screen.width / 2;

        boolean highlighted =
                widget.isHoveredOrFocused();

        boolean active = widget.isActive();

        long now = OneBlockUiAnimations.nowMillis();
        float pulse = highlighted
                ? (float) (0.5D + 0.5D * Math.sin(now / 145.0D))
                : 0.0F;

        int base = destructive
                ? 0xFF934D43
                : 0xFF64864B;

        int bright = destructive
                ? 0xFFFFB0A0
                : 0xFFCBE99D;

        int frameColor = active
                ? OneBlockUiAnimations.blend(
                base,
                bright,
                highlighted ? 0.28F + pulse * 0.62F : 0.12F
        )
                : 0xFF414B3A;

        frameColor = OneBlockUiAnimations.multiplyAlpha(
                frameColor,
                OneBlockUiAnimations.progress(screen)
        );

        int right = x + width;
        int bottom = y + height;

        // Внешняя рамка.
        graphics.outline(
                x - 1,
                y - 1,
                width + 2,
                height + 2,
                frameColor
        );

        // Акцент в левом верхнем углу.
        graphics.fill(
                x,
                y - 1,
                Math.min(right, x + 7),
                y + 1,
                frameColor
        );

        // Базовая нижняя линия.
        graphics.fill(
                x + 3,
                bottom - 1,
                right - 3,
                bottom,
                OneBlockUiAnimations.multiplyAlpha(
                        destructive ? 0x995B2824 : 0x99516F3C,
                        OneBlockUiAnimations.progress(screen)
                )
        );

        // Проходящий блик на кнопке.
        int travel = Math.max(1, width - 12);
        int sweepX = x + 5 + Math.floorMod(
                (int) (now / (highlighted ? 7L : 17L)),
                travel
        );

        int shimmer = OneBlockUiAnimations.multiplyAlpha(
                highlighted ? bright : base,
                active ? (highlighted ? 0.95F : 0.48F) : 0.2F
        );

        graphics.fill(
                sweepX,
                bottom - 1,
                Math.min(sweepX + 13, right - 3),
                bottom,
                shimmer
        );

        return true;
    }

    private static void drawWarningIcon(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int color,
            float appear
    ) {

        int iconColor = OneBlockUiAnimations.multiplyAlpha(
                color,
                appear
        );

        int dark = OneBlockUiAnimations.multiplyAlpha(
                0xFF41251E,
                appear
        );

        // Треугольник из пиксельных полос.
        graphics.fill(x + 6, y, x + 10, y + 2, iconColor);
        graphics.fill(x + 4, y + 2, x + 12, y + 4, iconColor);
        graphics.fill(x + 3, y + 4, x + 13, y + 6, iconColor);
        graphics.fill(x + 2, y + 6, x + 14, y + 8, iconColor);
        graphics.fill(x + 1, y + 8, x + 15, y + 10, iconColor);
        graphics.fill(x, y + 10, x + 16, y + 12, iconColor);

        // Восклицательный знак.
        graphics.fill(x + 7, y + 3, x + 9, y + 8, dark);
        graphics.fill(x + 7, y + 10, x + 9, y + 11, dark);
    }
}
