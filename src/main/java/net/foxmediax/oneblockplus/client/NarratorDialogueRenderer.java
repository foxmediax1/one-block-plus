package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.List;

/**
 * Визуальный рендерер диалогов Рассказчика One Block+.
 *
 * Особенности:
 * - тёмная лесная цветовая гамма;
 * - золотистая пиксельная рамка;
 * - адаптивная ширина панели;
 * - автоматический перенос длинных реплик;
 * - плавное появление и исчезновение;
 * - адаптация к разрешению экрана.
 */
public final class NarratorDialogueRenderer {

    private static final int PANEL_MAX_WIDTH = 560;

    private static final int PANEL_MIN_WIDTH = 220;

    private static final int PANEL_SCREEN_MARGIN = 32;

    private static final int PANEL_BOTTOM_MARGIN = 18;

    private static final int CONTENT_HORIZONTAL_PADDING = 48;

    private static final int PANEL_HEADER_HEIGHT = 25;

    private static final int BODY_START_OFFSET = 33;

    private static final int TEXT_LINE_HEIGHT = 11;

    private static final int PANEL_BASE_HEIGHT = 44;

    private NarratorDialogueRenderer() {
    }

    /**
     * Основной метод отображения диалога.
     */
    public static void render(
            GuiGraphicsExtractor graphics,
            Minecraft client,
            String message,
            int alpha,
            int screenWidth,
            int screenHeight
    ) {

        if (graphics == null
                || client == null
                || message == null
                || message.isBlank()
                || alpha <= 0
                || screenWidth <= 0
                || screenHeight <= 0) {

            return;
        }

        /*
         * Максимально доступная ширина.
         */
        int availableWidth =
                Math.min(
                        PANEL_MAX_WIDTH,
                        Math.max(
                                1,
                                screenWidth - PANEL_SCREEN_MARGIN
                        )
                );

        /*
         * Рассчитываем ширину текста с учётом
         * свободного места для рамки.
         */
        int textWidth =
                Math.max(
                        100,
                        availableWidth - CONTENT_HORIZONTAL_PADDING
                );

        /*
         * Переносим длинную реплику.
         */
        List<String> lines =
                wrapText(
                        client,
                        message,
                        textWidth
                );

        if (lines.isEmpty()) {
            return;
        }

        /*
         * Определяем ширину самой длинной строки.
         */
        int longestLineWidth = 0;

        for (String line : lines) {

            longestLineWidth =
                    Math.max(
                            longestLineWidth,
                            client.font.width(line)
                    );
        }

        /*
         * Панель подстраивается под содержимое.
         */
        int minimumWidth =
                Math.min(
                        PANEL_MIN_WIDTH,
                        availableWidth
                );

        int panelWidth =
                Math.min(
                        availableWidth,
                        Math.max(
                                minimumWidth,
                                longestLineWidth
                                        + CONTENT_HORIZONTAL_PADDING
                        )
                );

        /*
         * Центрируем панель.
         */
        int left =
                (screenWidth - panelWidth) / 2;

        int right =
                left + panelWidth;

        /*
         * Высота зависит от количества строк.
         */
        int panelHeight =
                PANEL_BASE_HEIGHT
                        + lines.size() * TEXT_LINE_HEIGHT;

        /*
         * Расположение в нижней части экрана.
         */
        int bottom =
                screenHeight - PANEL_BOTTOM_MARGIN;

        int top =
                bottom - panelHeight;

        /*
         * Плавное появление панели снизу вверх.
         */
        double appearance =
                smoothStep(alpha / 255.0D);

        int verticalOffset =
                (int) Math.round(
                        4.0D * (1.0D - appearance)
                );

        top += verticalOffset;

        bottom += verticalOffset;

        /*
         * ТЕНЬ.
         */
        graphics.fill(
                left - 4,
                top + 5,
                right + 4,
                bottom + 5,
                withAlpha(
                        0x000000,
                        multiplyAlpha(alpha, 115)
                )
        );

        /*
         * ВНЕШНЯЯ ЗОЛОТИСТАЯ РАМКА.
         */
        graphics.fill(
                left,
                top,
                right,
                bottom,
                withAlpha(
                        0x8D7548,
                        multiplyAlpha(alpha, 215)
                )
        );

        /*
         * ВНУТРЕННЯЯ ТЁМНАЯ РАМКА.
         */
        graphics.fill(
                left + 1,
                top + 1,
                right - 1,
                bottom - 1,
                withAlpha(
                        0x1D2A22,
                        multiplyAlpha(alpha, 245)
                )
        );

        /*
         * ОСНОВНАЯ ПОВЕРХНОСТЬ.
         */
        graphics.fill(
                left + 3,
                top + 3,
                right - 3,
                bottom - 3,
                withAlpha(
                        0x0A1310,
                        multiplyAlpha(alpha, 238)
                )
        );

        /*
         * ВНУТРЕННЯЯ ОБЛАСТЬ.
         */
        graphics.fill(
                left + 5,
                top + 5,
                right - 5,
                bottom - 5,
                withAlpha(
                        0x101B16,
                        multiplyAlpha(alpha, 220)
                )
        );

        /*
         * ВЕРХНЯЯ ДЕКОРАТИВНАЯ ПОЛОСКА.
         */
        graphics.fill(
                left + 14,
                top + 5,
                right - 14,
                top + 6,
                withAlpha(
                        0xD6B66A,
                        multiplyAlpha(alpha, 210)
                )
        );

        /*
         * ЛЕВЫЙ ЗЕЛЁНЫЙ АКЦЕНТ.
         */
        graphics.fill(
                left + 7,
                top + 13,
                left + 9,
                bottom - 13,
                withAlpha(
                        0x72966B,
                        multiplyAlpha(alpha, 210)
                )
        );

        /*
         * ПИКСЕЛЬНЫЙ ОРНАМЕНТ.
         */
        drawDiamond(
                graphics,
                left + 21,
                top + 16,
                alpha
        );

        /*
         * ЗАГОЛОВОК.
         *
         * Исправлено вертикальное положение:
         * раньше было top + 8.
         * Теперь top + 12 — текст выровнен с ромбом.
         */
        graphics.text(
                client.font,
                "РАССКАЗЧИК",
                left + 34,
                top + 12,
                withAlpha(
                        0xE8C77E,
                        alpha
                )
        );

        /*
         * РАЗДЕЛИТЕЛЬ МЕЖДУ ЗАГОЛОВКОМ И РЕПЛИКОЙ.
         */
        graphics.fill(
                left + 18,
                top + PANEL_HEADER_HEIGHT,
                right - 18,
                top + PANEL_HEADER_HEIGHT + 1,
                withAlpha(
                        0x526447,
                        multiplyAlpha(alpha, 180)
                )
        );

        /*
         * ОСНОВНОЙ ТЕКСТ.
         */
        int textX =
                left + 21;

        int textY =
                top + BODY_START_OFFSET;

        int textColor =
                withAlpha(
                        0xF0F1E8,
                        alpha
                );

        for (int i = 0; i < lines.size(); i++) {

            graphics.text(
                    client.font,
                    lines.get(i),
                    textX,
                    textY + i * TEXT_LINE_HEIGHT,
                    textColor
            );
        }

        /*
         * ПИКСЕЛЬНЫЕ УГЛЫ.
         */
        drawPixelCorners(
                graphics,
                left,
                top,
                right,
                bottom,
                alpha
        );
    }

    /**
     * Автоматический перенос текста по словам.
     */
    private static List<String> wrapText(
            Minecraft client,
            String text,
            int maxWidth
    ) {

        List<String> result =
                new ArrayList<>();

        if (text == null || text.isBlank()) {
            return result;
        }

        String[] words =
                text.trim().split("\\s+");

        StringBuilder currentLine =
                new StringBuilder();

        for (String word : words) {

            if (currentLine.isEmpty()) {

                currentLine.append(word);

                continue;
            }

            String candidate =
                    currentLine + " " + word;

            if (client.font.width(candidate) <= maxWidth) {

                currentLine.append(" ")
                        .append(word);

            } else {

                result.add(
                        currentLine.toString()
                );

                currentLine.setLength(0);

                currentLine.append(word);
            }
        }

        if (!currentLine.isEmpty()) {

            result.add(
                    currentLine.toString()
            );
        }

        return result;
    }

    /**
     * Рисует небольшой пиксельный ромб.
     */
    private static void drawDiamond(
            GuiGraphicsExtractor graphics,
            int centerX,
            int centerY,
            int alpha
    ) {

        int color =
                withAlpha(
                        0xD6B66A,
                        multiplyAlpha(alpha, 235)
                );

        int highlight =
                withAlpha(
                        0xFFF0B8,
                        multiplyAlpha(alpha, 220)
                );

        graphics.fill(
                centerX - 1,
                centerY - 4,
                centerX + 1,
                centerY - 2,
                color
        );

        graphics.fill(
                centerX - 3,
                centerY - 2,
                centerX + 3,
                centerY + 2,
                color
        );

        graphics.fill(
                centerX - 1,
                centerY + 2,
                centerX + 1,
                centerY + 4,
                color
        );

        graphics.fill(
                centerX - 1,
                centerY - 1,
                centerX + 1,
                centerY + 1,
                highlight
        );
    }

    /**
     * Декоративные углы в пиксельном стиле.
     */
    private static void drawPixelCorners(
            GuiGraphicsExtractor graphics,
            int left,
            int top,
            int right,
            int bottom,
            int alpha
    ) {

        int color =
                withAlpha(
                        0xC6A86B,
                        multiplyAlpha(alpha, 215)
                );

        /*
         * ВЕРХНИЙ ЛЕВЫЙ УГОЛ.
         */
        graphics.fill(
                left + 2,
                top + 2,
                left + 11,
                top + 4,
                color
        );

        graphics.fill(
                left + 2,
                top + 2,
                left + 4,
                top + 11,
                color
        );

        /*
         * ВЕРХНИЙ ПРАВЫЙ УГОЛ.
         */
        graphics.fill(
                right - 11,
                top + 2,
                right - 2,
                top + 4,
                color
        );

        graphics.fill(
                right - 4,
                top + 2,
                right - 2,
                top + 11,
                color
        );

        /*
         * НИЖНИЙ ЛЕВЫЙ УГОЛ.
         */
        graphics.fill(
                left + 2,
                bottom - 4,
                left + 11,
                bottom - 2,
                color
        );

        graphics.fill(
                left + 2,
                bottom - 11,
                left + 4,
                bottom - 2,
                color
        );

        /*
         * НИЖНИЙ ПРАВЫЙ УГОЛ.
         */
        graphics.fill(
                right - 11,
                bottom - 4,
                right - 2,
                bottom - 2,
                color
        );

        graphics.fill(
                right - 4,
                bottom - 11,
                right - 2,
                bottom - 2,
                color
        );
    }

    /**
     * Плавная функция анимации.
     */
    private static double smoothStep(
            double value
    ) {

        return value * value * (3.0D - 2.0D * value);
    }

    /**
     * Умножает прозрачность на коэффициент.
     */
    private static int multiplyAlpha(
            int alpha,
            int multiplier
    ) {

        return alpha * multiplier / 255;
    }

    /**
     * Добавляет альфа-канал к цвету.
     */
    private static int withAlpha(
            int color,
            int alpha
    ) {

        return (alpha << 24)
                | (color & 0x00FFFFFF);
    }
}