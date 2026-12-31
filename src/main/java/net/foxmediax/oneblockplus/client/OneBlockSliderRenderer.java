package net.foxmediax.oneblockplus.client;

import net.foxmediax.oneblockplus.mixin.OneBlockSliderValueAccessor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class OneBlockSliderRenderer {

    private OneBlockSliderRenderer() {
    }

    /**
     * Проверяет, нужно ли заменять ванильную отрисовку.
     */
    public static boolean shouldReplaceVanillaRendering(
            AbstractSliderButton slider
    ) {

        if (slider == null || !slider.visible) {
            return false;
        }

        Screen screen =
                Minecraft.getInstance().screen;

        return OneBlockMenuPainter.shouldStyleVanillaWidgets(screen)
                && slider.getWidth() >= 50
                && slider.getHeight() >= 18;
    }

    /**
     * Полная фирменная отрисовка ползунка.
     *
     * Стандартный фон Minecraft здесь не используется.
     */
    public static void render(
            AbstractSliderButton slider,
            GuiGraphicsExtractor graphics
    ) {

        if (!shouldReplaceVanillaRendering(slider)) {
            return;
        }

        Minecraft client =
                Minecraft.getInstance();

        double rawValue =
                ((OneBlockSliderValueAccessor) slider)
                        .oneblockplus$getSliderValue();

        double value =
                Math.max(
                        0.0D,
                        Math.min(1.0D, rawValue)
                );

        int x =
                slider.getX();

        int y =
                slider.getY();

        int width =
                slider.getWidth();

        int height =
                slider.getHeight();

        float alpha =
                slider.getAlpha();

        boolean active =
                slider.isActive();

        boolean highlighted =
                slider.isHoveredOrFocused();

        long now =
                OneBlockUiAnimations.nowMillis();

        float pulse =
                highlighted
                        ? (float) (
                        0.5D
                                + 0.5D * Math.sin(now / 145.0D)
                )
                        : 0.0F;

        /*
         * ==========================================
         * ЦВЕТА
         * ==========================================
         */

        int background =
                active
                        ? 0xF00D190F
                        : 0xDD101710;

        int border =
                !active
                        ? 0xFF354331
                        : highlighted
                        ? OneBlockUiAnimations.blend(
                        0xFF789956,
                        0xFFD8EBA9,
                        pulse
                )
                        : 0xFF526B3C;

        int accent =
                !active
                        ? 0xFF59684D
                        : highlighted
                        ? OneBlockUiAnimations.blend(
                        0xFF94B968,
                        0xFFD7F0AA,
                        pulse
                )
                        : 0xFF91B568;

        int textColor =
                active
                        ? 0xFFE7EFD9
                        : 0xFF82907A;

        /*
         * ==========================================
         * ВНЕШНЯЯ ПАНЕЛЬ
         * ==========================================
         */

        graphics.fill(
                x + 1,
                y + 2,
                x + width + 1,
                y + height + 2,
                color(0x70000000, alpha)
        );

        graphics.fill(
                x,
                y,
                x + width,
                y + height,
                color(background, alpha)
        );

        graphics.outline(
                x,
                y,
                width,
                height,
                color(border, alpha)
        );

        /*
         * Левая декоративная полоса.
         */
        graphics.fill(
                x + 1,
                y + 4,
                x + 4,
                y + height - 4,
                color(accent, alpha)
        );

        /*
         * Верхний световой кант.
         */
        graphics.fill(
                x + 5,
                y + 1,
                x + width - 2,
                y + 2,
                color(
                        highlighted
                                ? 0xFF829F61
                                : 0xFF354A31,
                        alpha
                )
        );

        /*
         * ==========================================
         * НАЗВАНИЕ ПАРАМЕТРА
         * ==========================================
         *
         * Используем исходное сообщение Minecraft.
         * Оно уже содержит актуальное значение настройки.
         *
         * Отдельный процент справа не рисуем, чтобы
         * избежать дублирования текста.
         */

        Component message =
                slider.getMessage();

        graphics.text(
                client.font,
                message,
                x + 12,
                y + 6,
                color(textColor, alpha),
                true
        );

        /*
         * ==========================================
         * ДОРОЖКА ПОЛЗУНКА
         * ==========================================
         */

        int trackX =
                x + 12;

        int trackWidth =
                width - 24;

        int trackHeight =
                4;

        int trackY =
                y + height - 11;

        if (trackWidth < 12) {
            return;
        }

        /*
         * Неактивная часть дорожки.
         */
        graphics.fill(
                trackX,
                trackY,
                trackX + trackWidth,
                trackY + trackHeight,
                color(0xFF263528, alpha)
        );

        /*
         * Тонкая внутренняя линия.
         */
        graphics.fill(
                trackX,
                trackY,
                trackX + trackWidth,
                trackY + 1,
                color(0xFF40523A, alpha)
        );

        /*
         * Положение бегунка.
         */
        int knobWidth = 10;

        int minCenter =
                trackX + knobWidth / 2;

        int maxCenter =
                trackX + trackWidth - knobWidth / 2;

        int knobCenter =
                minCenter
                        + (int) Math.round(
                        (maxCenter - minCenter) * value
                );

        /*
         * Заполненная часть.
         */
        graphics.fill(
                trackX,
                trackY + 1,
                knobCenter,
                trackY + trackHeight,
                color(accent, alpha)
        );

        /*
         * ==========================================
         * ДВИЖУЩИЙСЯ СВЕТОВОЙ АКЦЕНТ
         * ==========================================
         */

        if (active && highlighted) {

            int filledWidth =
                    knobCenter - trackX;

            if (filledWidth > 18) {

                int shineWidth =
                        Math.min(12, filledWidth);

                int shineX =
                        trackX
                                + Math.floorMod(
                                (int) (now / 10L),
                                Math.max(
                                        1,
                                        filledWidth - shineWidth
                                )
                        );

                graphics.fill(
                        shineX,
                        trackY + 1,
                        shineX + shineWidth,
                        trackY + trackHeight,
                        color(0xFFD5EBA9, alpha)
                );
            }
        }

        /*
         * ==========================================
         * БЕГУНОК
         * ==========================================
         */

        int knobHeight = 15;

        int knobY =
                trackY - (knobHeight - trackHeight) / 2;

        /*
         * Мягкая тень.
         */
        graphics.fill(
                knobCenter - 6,
                knobY + 2,
                knobCenter + 6,
                knobY + knobHeight + 2,
                color(0x65000000, alpha)
        );

        /*
         * Внешний корпус.
         */
        graphics.fill(
                knobCenter - 5,
                knobY,
                knobCenter + 5,
                knobY + knobHeight,
                color(
                        active
                                ? 0xFF526D3D
                                : 0xFF4A5545,
                        alpha
                )
        );

        /*
         * Светлая внутренняя поверхность.
         */
        graphics.fill(
                knobCenter - 3,
                knobY + 2,
                knobCenter + 3,
                knobY + knobHeight - 2,
                color(
                        active
                                ? 0xFFDCEBC4
                                : 0xFF86927A,
                        alpha
                )
        );

        /*
         * Центральная световая полоса.
         */
        graphics.fill(
                knobCenter - 1,
                knobY + 4,
                knobCenter + 2,
                knobY + knobHeight - 4,
                color(
                        active
                                ? 0xFFFFFFFF
                                : 0xFFABB49F,
                        alpha
                )
        );

        /*
         * Контур бегунка.
         */
        graphics.outline(
                knobCenter - 5,
                knobY,
                10,
                knobHeight,
                color(
                        active
                                ? 0xFF344A2B
                                : 0xFF394238,
                        alpha
                )
        );

        /*
         * Дополнительный световой акцент при наведении.
         */
        if (highlighted && active) {

            graphics.fill(
                    knobCenter - 1,
                    knobY - 2,
                    knobCenter + 2,
                    knobY,
                    color(0xFFE0F3B9, alpha)
            );
        }
    }

    private static int color(
            int color,
            float alpha
    ) {

        return OneBlockUiAnimations.multiplyAlpha(
                color,
                alpha
        );
    }
}