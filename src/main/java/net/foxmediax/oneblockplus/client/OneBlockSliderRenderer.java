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

    public static void render(
            AbstractSliderButton slider,
            GuiGraphicsExtractor graphics
    ) {

        Minecraft client =
                Minecraft.getInstance();

        Screen screen =
                client.screen;

        /*
         * Оформление применяется только к меню
         * и страницам настроек, но не к игровому HUD.
         */
        if (!OneBlockMenuPainter.shouldStyleVanillaWidgets(screen)) {
            return;
        }

        if (!slider.visible) {
            return;
        }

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

        if (width < 50 || height < 16) {
            return;
        }

        boolean active =
                slider.isActive();

        boolean focused =
                slider.isHoveredOrFocused();

        long now =
                OneBlockUiAnimations.nowMillis();

        float pulse =
                focused
                        ? (float) (
                        0.5D
                                + 0.5D * Math.sin(now / 160.0D)
                )
                        : 0.0F;

        int border =
                !active
                        ? 0xFF344232
                        : focused
                        ? OneBlockUiAnimations.blend(
                        0xFF7C9C59,
                        0xFFD8EBA9,
                        pulse
                )
                        : 0xFF526B3C;

        int background =
                !active
                        ? 0xDD101710
                        : 0xEF0D190F;

        /*
         * Полностью заменяем стандартную подложку.
         */
        graphics.fill(
                x,
                y,
                x + width,
                y + height,
                background
        );

        graphics.outline(
                x,
                y,
                width,
                height,
                border
        );

        /*
         * Название параметра.
         */
        Component message =
                slider.getMessage();

        graphics.text(
                client.font,
                message,
                x + 10,
                y + 3,
                active ? 0xFFE6EDD9 : 0xFF788571,
                false
        );

        /*
         * Процент справа.
         */
        String percentage =
                Math.round(value * 100.0D) + "%";

        graphics.text(
                client.font,
                Component.literal(percentage),
                x + width - client.font.width(percentage) - 10,
                y + 3,
                active ? 0xFFB8CE98 : 0xFF65715F,
                false
        );

        /*
         * Дорожка.
         */
        int trackX =
                x + 10;

        int trackWidth =
                width - 20;

        int trackY =
                y + height - 7;

        graphics.fill(
                trackX,
                trackY,
                trackX + trackWidth,
                trackY + 3,
                0xFF293629
        );

        int filledWidth =
                (int) Math.round(trackWidth * value);

        int accent =
                active
                        ? 0xFF91B568
                        : 0xFF56664B;

        if (filledWidth > 0) {

            graphics.fill(
                    trackX,
                    trackY,
                    trackX + filledWidth,
                    trackY + 3,
                    accent
            );
        }

        /*
         * Движущийся световой штрих.
         */
        if (active && focused && filledWidth > 8) {

            int shineWidth =
                    Math.min(14, filledWidth);

            int shineX =
                    trackX
                            + Math.floorMod(
                            (int) (now / 9L),
                            Math.max(1, filledWidth - shineWidth + 1)
                    );

            graphics.fill(
                    shineX,
                    trackY,
                    shineX + shineWidth,
                    trackY + 3,
                    0xFFCEEAA4
            );
        }

        /*
         * Ползунок-рукоятка.
         */
        int knobCenter =
                trackX + filledWidth;

        int knobY =
                trackY - 4;

        graphics.fill(
                knobCenter - 3,
                knobY,
                knobCenter + 4,
                knobY + 11,
                active ? 0xFFE0EDC3 : 0xFF65715F
        );

        graphics.outline(
                knobCenter - 3,
                knobY,
                7,
                11,
                active ? 0xFF405333 : 0xFF394238
        );

        graphics.fill(
                knobCenter - 1,
                knobY + 2,
                knobCenter + 2,
                knobY + 4,
                active ? 0xFFFFFFFF : 0xFF99A18E
        );
    }
}