package net.foxmediax.oneblockplus.client;

import net.foxmediax.oneblockplus.mixin.OneBlockSliderValueAccessor;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.screens.Screen;

public final class OneBlockSliderRenderer {

    private OneBlockSliderRenderer() {
    }

    public static boolean shouldReplaceVanillaRendering(
            AbstractSliderButton slider
    ) {

        if (slider == null || !slider.visible) {
            return false;
        }

        Screen screen = Minecraft.getInstance().screen;

        return OneBlockOptionButtonRenderer.shouldStyleSettingsScreen(screen)
                && slider.getWidth() >= 50
                && slider.getHeight() >= 18;
    }

    public static void render(
            AbstractSliderButton slider,
            GuiGraphicsExtractor graphics
    ) {

        if (!shouldReplaceVanillaRendering(slider)) {
            return;
        }

        Minecraft client = Minecraft.getInstance();

        double rawValue =
                ((OneBlockSliderValueAccessor) slider)
                        .oneblockplus$getSliderValue();

        double value = Math.max(
                0.0D,
                Math.min(1.0D, rawValue)
        );

        int x = slider.getX();
        int y = slider.getY();

        int width = slider.getWidth();
        int height = slider.getHeight();

        float alpha = slider.getAlpha();

        boolean active = slider.isActive();
        boolean highlighted = slider.isHoveredOrFocused();

        long now = OneBlockUiAnimations.nowMillis();

        float pulse = highlighted
                ? (float) (
                0.5D + 0.5D * Math.sin(now / 145.0D)
        )
                : 0.0F;

        int background =
                active ? 0xF00D190F : 0xDD101710;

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
                active ? 0xFFE7EFD9 : 0xFF82907A;

        /*
         * ==========================================
         * ФОН ПОЛЗУНКА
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

        graphics.fill(
                x + 1,
                y + 3,
                x + 4,
                y + height - 3,
                color(accent, alpha)
        );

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
         * Сообщение Minecraft уже содержит актуальное
         * значение параметра.
         */

        int textY =
                y + Math.max(
                        2,
                        Math.min(5, (height - 14) / 3)
                );

        graphics.text(
                client.font,
                slider.getMessage(),
                x + 10,
                textY,
                color(textColor, alpha),
                true
        );

        /*
         * ==========================================
         * ДОРОЖКА
         * ==========================================
         *
         * Она располагается в нижней части строки.
         * При стандартной высоте 20 px не пересекается
         * с текстом.
         */

        int trackX = x + 10;
        int trackWidth = width - 20;

        int trackHeight = 2;
        int trackY = y + height - 5;

        if (trackWidth < 16) {
            return;
        }

        graphics.fill(
                trackX,
                trackY,
                trackX + trackWidth,
                trackY + trackHeight,
                color(0xFF263528, alpha)
        );

        graphics.fill(
                trackX,
                trackY,
                trackX + trackWidth,
                trackY + 1,
                color(0xFF40523A, alpha)
        );

        /*
         * ==========================================
         * ПОЗИЦИЯ БЕГУНКА
         * ==========================================
         */

        int knobWidth = 8;
        int knobHeight = 8;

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
         * Заполненная часть дорожки.
         */
        graphics.fill(
                trackX,
                trackY,
                knobCenter,
                trackY + trackHeight,
                color(accent, alpha)
        );

        /*
         * Световой штрих при наведении.
         */
        if (active && highlighted) {

            int filledWidth =
                    knobCenter - trackX;

            if (filledWidth > 18) {

                int shineWidth =
                        Math.min(10, filledWidth);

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
                        trackY,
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

        int knobY =
                trackY - (knobHeight - trackHeight) / 2;

        graphics.fill(
                knobCenter - knobWidth / 2,
                knobY + 1,
                knobCenter + knobWidth / 2,
                knobY + knobHeight + 1,
                color(0x65000000, alpha)
        );

        graphics.fill(
                knobCenter - knobWidth / 2,
                knobY,
                knobCenter + knobWidth / 2,
                knobY + knobHeight,
                color(
                        active
                                ? 0xFFDCEBC4
                                : 0xFF86927A,
                        alpha
                )
        );

        graphics.fill(
                knobCenter - 1,
                knobY + 2,
                knobCenter + 2,
                knobY + knobHeight - 2,
                color(
                        active
                                ? 0xFFFFFFFF
                                : 0xFFABB49F,
                        alpha
                )
        );

        graphics.outline(
                knobCenter - knobWidth / 2,
                knobY,
                knobWidth,
                knobHeight,
                color(
                        active
                                ? 0xFF344A2B
                                : 0xFF394238,
                        alpha
                )
        );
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