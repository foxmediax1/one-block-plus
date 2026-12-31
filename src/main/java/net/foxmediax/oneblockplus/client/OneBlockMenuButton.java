package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

public final class OneBlockMenuButton extends AbstractButton {

    public enum Icon {
        GRASS,
        COMPASS,
        SETTINGS,
        EXIT,
        RESUME,
        SAVE,
        VIDEO,
        SOUND,
        CONTROLS,
        LANGUAGE,
        ACCESSIBILITY,
        CHAT,
        BACK,
        PICKAXE,
        EMERALD,
        BEEHIVE
    }

    private final Runnable action;
    private final Icon icon;
    private final boolean featured;

    private final long appearanceStart;

    public OneBlockMenuButton(
            int x,
            int y,
            int width,
            int height,
            Component label,
            Icon icon,
            boolean featured,
            Runnable action
    ) {

        super(x, y, width, height, label);

        this.icon = icon == null
                ? Icon.GRASS
                : icon;

        this.featured = featured;
        this.action = action;

        this.appearanceStart =
                OneBlockUiAnimations.nowMillis();
    }

    @Override
    protected void extractContents(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        long now =
                OneBlockUiAnimations.nowMillis();

        float appearance =
                OneBlockUiAnimations.easeOutCubic(
                        (now - appearanceStart) / 470.0F
                );

        int entranceOffset =
                Math.round((1.0F - appearance) * 8.0F);

        int x = getX();
        int y = getY() + entranceOffset;

        int right = x + getWidth();
        int bottom = y + getHeight();

        boolean highlighted =
                isHoveredOrFocused();

        boolean active =
                isActive();

        float pulse =
                highlighted
                        ? (float) (
                        0.5
                                + 0.5 * Math.sin(now / 135.0)
                )
                        : 0.0F;

        int background;
        int border;
        int accent;
        int textColor;

        if (!active) {

            background = 0xB20B110A;
            border = 0xFF3C4934;
            accent = 0xFF45543A;
            textColor = 0xFF77836D;

        } else if (highlighted) {

            background = 0xF02E4827;

            border = OneBlockUiAnimations.blend(
                    0xFF89A863,
                    0xFFE0F2B9,
                    pulse
            );

            accent = OneBlockUiAnimations.blend(
                    0xFFAACD78,
                    0xFFE0F2B9,
                    pulse
            );

            textColor = 0xFFFFFFFF;

        } else if (featured) {

            background = 0xE42A4024;
            border = 0xFF88A95F;
            accent = 0xFFAED07B;
            textColor = 0xFFF0F5E7;

        } else {

            background = 0xD5132114;
            border = 0xFF526B3C;
            accent = 0xFF789956;
            textColor = 0xFFDDE7D0;
        }

        float visibility =
                0.18F + appearance * 0.82F;

        graphics.fill(
                x,
                y,
                right,
                bottom,
                OneBlockUiAnimations.multiplyAlpha(
                        background,
                        visibility
                )
        );

        graphics.fill(
                x,
                y,
                x + 4,
                bottom,
                OneBlockUiAnimations.multiplyAlpha(
                        accent,
                        visibility
                )
        );

        graphics.fill(
                x + 4,
                y,
                right,
                y + 1,
                OneBlockUiAnimations.multiplyAlpha(
                        border,
                        visibility
                )
        );

        graphics.fill(
                x + 4,
                bottom - 1,
                right,
                bottom,
                OneBlockUiAnimations.multiplyAlpha(
                        border,
                        visibility
                )
        );

        graphics.fill(
                x,
                y,
                x + 1,
                bottom,
                OneBlockUiAnimations.multiplyAlpha(
                        border,
                        visibility
                )
        );

        graphics.fill(
                right - 1,
                y,
                right,
                bottom,
                OneBlockUiAnimations.multiplyAlpha(
                        border,
                        visibility
                )
        );

        /*
         * Пиксельная иконка с лёгким движением.
         */
        int iconBob =
                highlighted
                        ? Math.round((float) Math.sin(now / 120.0))
                        : 0;

        drawIcon(
                graphics,
                icon,
                x + 12,
                y + (getHeight() - 18) / 2 + iconBob,
                18,
                visibility
        );

        graphics.text(
                Minecraft.getInstance().font,
                getMessage(),
                x + 38,
                y + (getHeight() - 8) / 2,
                OneBlockUiAnimations.multiplyAlpha(
                        textColor,
                        visibility
                ),
                true
        );

        int arrowShift =
                highlighted
                        ? 2 + Math.round(pulse * 2.0F)
                        : 0;

        graphics.text(
                Minecraft.getInstance().font,
                Component.literal(">"),
                right - 16 + arrowShift,
                y + (getHeight() - 8) / 2,
                OneBlockUiAnimations.multiplyAlpha(
                        highlighted
                                ? 0xFFD8EFAE
                                : 0xFF91AC72,
                        visibility
                ),
                true
        );

        /*
         * Появляющаяся нижняя линия.
         */
        int underlineWidth =
                Math.round((getWidth() - 12) * appearance);

        if (underlineWidth > 0) {

            graphics.fill(
                    x + 5,
                    bottom - 2,
                    Math.min(right - 5, x + 5 + underlineWidth),
                    bottom - 1,
                    OneBlockUiAnimations.multiplyAlpha(
                            highlighted
                                    ? 0xFFD4ECA5
                                    : 0xFF789956,
                            visibility
                    )
            );
        }

        /*
         * При наведении появляется дополнительное свечение.
         */
        if (highlighted && active) {

            int glowWidth =
                    Math.max(1, Math.round(3.0F + pulse * 3.0F));

            graphics.fill(
                    x + 4,
                    y + 4,
                    x + 4 + glowWidth,
                    bottom - 4,
                    0x609FCB70
            );
        }
    }

    @Override
    public void onPress(InputWithModifiers input) {

        if (isActive() && action != null) {
            action.run();
        }
    }

    @Override
    protected void updateWidgetNarration(
            NarrationElementOutput output
    ) {

        defaultButtonNarrationText(output);
    }

    /**
     * Отрисовка пиксельной иконки.
     */
    public static void drawIcon(
            GuiGraphicsExtractor graphics,
            Icon icon,
            int x,
            int y,
            int size,
            float alpha
    ) {

        if (icon == null || size <= 0) {
            return;
        }

        int unit = Math.max(1, size / 16);

        int offset =
                (size - unit * 16) / 2;

        int ox = x + offset;
        int oy = y + offset;

        int dark = 0xFF26351E;
        int green = 0xFF8FAF62;
        int light = 0xFFD6E9AB;
        int brown = 0xFF805634;
        int gold = 0xFFE2B64F;
        int white = 0xFFE8F0D8;

        switch (icon) {

            case GRASS -> {

                pixel(graphics, ox, oy, unit, 2, 4, 12, 10, dark, alpha);
                pixel(graphics, ox, oy, unit, 3, 5, 10, 8, brown, alpha);

                pixel(graphics, ox, oy, unit, 2, 3, 12, 3, green, alpha);
                pixel(graphics, ox, oy, unit, 4, 2, 3, 1, light, alpha);
                pixel(graphics, ox, oy, unit, 10, 2, 2, 1, light, alpha);

                pixel(graphics, ox, oy, unit, 4, 9, 8, 1, 0xFF60412C, alpha);
                pixel(graphics, ox, oy, unit, 5, 12, 6, 1, 0xFF60412C, alpha);
            }

            case COMPASS -> {

                pixel(graphics, ox, oy, unit, 6, 1, 4, 2, dark, alpha);
                pixel(graphics, ox, oy, unit, 4, 3, 2, 2, dark, alpha);
                pixel(graphics, ox, oy, unit, 10, 3, 2, 2, dark, alpha);
                pixel(graphics, ox, oy, unit, 3, 5, 2, 6, dark, alpha);
                pixel(graphics, ox, oy, unit, 11, 5, 2, 6, dark, alpha);
                pixel(graphics, ox, oy, unit, 4, 11, 2, 2, dark, alpha);
                pixel(graphics, ox, oy, unit, 10, 11, 2, 2, dark, alpha);
                pixel(graphics, ox, oy, unit, 6, 13, 4, 2, dark, alpha);

                pixel(graphics, ox, oy, unit, 6, 3, 4, 10, light, alpha);
                pixel(graphics, ox, oy, unit, 4, 5, 8, 6, green, alpha);
                pixel(graphics, ox, oy, unit, 7, 4, 2, 7, 0xFFB64E43, alpha);
                pixel(graphics, ox, oy, unit, 7, 7, 2, 4, white, alpha);
            }

            case SETTINGS -> {

                pixel(graphics, ox, oy, unit, 6, 1, 4, 14, green, alpha);
                pixel(graphics, ox, oy, unit, 1, 6, 14, 4, green, alpha);
                pixel(graphics, ox, oy, unit, 3, 3, 10, 10, green, alpha);

                pixel(graphics, ox, oy, unit, 6, 6, 4, 4, dark, alpha);
                pixel(graphics, ox, oy, unit, 7, 7, 2, 2, light, alpha);
            }

            case EXIT -> {

                pixel(graphics, ox, oy, unit, 3, 1, 9, 14, dark, alpha);
                pixel(graphics, ox, oy, unit, 5, 3, 5, 10, brown, alpha);
                pixel(graphics, ox, oy, unit, 8, 8, 1, 1, gold, alpha);

                pixel(graphics, ox, oy, unit, 1, 6, 6, 2, light, alpha);
                pixel(graphics, ox, oy, unit, 1, 4, 2, 6, light, alpha);
                pixel(graphics, ox, oy, unit, 1, 4, 2, 2, light, alpha);
                pixel(graphics, ox, oy, unit, 1, 8, 2, 2, light, alpha);
            }

            case RESUME -> {

                pixel(graphics, ox, oy, unit, 4, 2, 3, 12, green, alpha);
                pixel(graphics, ox, oy, unit, 7, 4, 3, 8, light, alpha);
                pixel(graphics, ox, oy, unit, 10, 6, 2, 4, light, alpha);
                pixel(graphics, ox, oy, unit, 12, 7, 2, 2, light, alpha);
            }

            case SAVE -> {

                pixel(graphics, ox, oy, unit, 2, 2, 12, 12, dark, alpha);
                pixel(graphics, ox, oy, unit, 4, 3, 8, 10, green, alpha);
                pixel(graphics, ox, oy, unit, 5, 3, 6, 3, light, alpha);
                pixel(graphics, ox, oy, unit, 5, 8, 6, 4, brown, alpha);
                pixel(graphics, ox, oy, unit, 7, 9, 2, 2, white, alpha);
            }

            case VIDEO -> {

                pixel(graphics, ox, oy, unit, 1, 3, 14, 10, dark, alpha);
                pixel(graphics, ox, oy, unit, 3, 5, 10, 6, green, alpha);
                pixel(graphics, ox, oy, unit, 5, 13, 6, 1, light, alpha);
                pixel(graphics, ox, oy, unit, 7, 11, 2, 3, light, alpha);
            }

            case SOUND -> {

                pixel(graphics, ox, oy, unit, 2, 6, 4, 5, green, alpha);
                pixel(graphics, ox, oy, unit, 5, 4, 4, 9, light, alpha);
                pixel(graphics, ox, oy, unit, 10, 5, 2, 6, green, alpha);
                pixel(graphics, ox, oy, unit, 12, 3, 2, 10, light, alpha);
            }

            case CONTROLS -> {

                pixel(graphics, ox, oy, unit, 1, 3, 14, 10, dark, alpha);
                pixel(graphics, ox, oy, unit, 2, 4, 12, 8, green, alpha);

                for (int row = 0; row < 2; row++) {
                    for (int column = 0; column < 4; column++) {
                        pixel(
                                graphics,
                                ox,
                                oy,
                                unit,
                                3 + column * 3,
                                5 + row * 3,
                                2,
                                2,
                                light,
                                alpha
                        );
                    }
                }
            }

            case LANGUAGE -> {

                pixel(graphics, ox, oy, unit, 6, 1, 4, 14, green, alpha);
                pixel(graphics, ox, oy, unit, 3, 3, 10, 10, green, alpha);
                pixel(graphics, ox, oy, unit, 4, 4, 8, 8, dark, alpha);
                pixel(graphics, ox, oy, unit, 5, 5, 6, 6, light, alpha);
                pixel(graphics, ox, oy, unit, 7, 5, 2, 6, green, alpha);
                pixel(graphics, ox, oy, unit, 5, 7, 6, 2, green, alpha);
            }

            case ACCESSIBILITY -> {

                pixel(graphics, ox, oy, unit, 7, 1, 3, 3, light, alpha);
                pixel(graphics, ox, oy, unit, 5, 5, 7, 2, green, alpha);
                pixel(graphics, ox, oy, unit, 7, 7, 3, 4, green, alpha);
                pixel(graphics, ox, oy, unit, 4, 9, 2, 5, light, alpha);
                pixel(graphics, ox, oy, unit, 11, 9, 2, 5, light, alpha);
                pixel(graphics, ox, oy, unit, 5, 12, 2, 3, light, alpha);
                pixel(graphics, ox, oy, unit, 10, 12, 2, 3, light, alpha);
            }

            case CHAT -> {

                pixel(graphics, ox, oy, unit, 2, 3, 12, 9, dark, alpha);
                pixel(graphics, ox, oy, unit, 3, 4, 10, 6, green, alpha);
                pixel(graphics, ox, oy, unit, 4, 6, 2, 2, light, alpha);
                pixel(graphics, ox, oy, unit, 7, 6, 2, 2, light, alpha);
                pixel(graphics, ox, oy, unit, 10, 6, 2, 2, light, alpha);
                pixel(graphics, ox, oy, unit, 4, 11, 3, 3, dark, alpha);
            }

            case BACK -> {

                pixel(graphics, ox, oy, unit, 2, 7, 11, 2, green, alpha);
                pixel(graphics, ox, oy, unit, 2, 7, 5, 2, light, alpha);
                pixel(graphics, ox, oy, unit, 2, 5, 3, 2, light, alpha);
                pixel(graphics, ox, oy, unit, 2, 9, 3, 2, light, alpha);
                pixel(graphics, ox, oy, unit, 11, 5, 2, 6, green, alpha);
            }

            case PICKAXE -> {

                pixel(graphics, ox, oy, unit, 5, 5, 2, 10, brown, alpha);
                pixel(graphics, ox, oy, unit, 7, 3, 2, 3, brown, alpha);
                pixel(graphics, ox, oy, unit, 2, 2, 10, 2, light, alpha);
                pixel(graphics, ox, oy, unit, 1, 4, 3, 2, green, alpha);
                pixel(graphics, ox, oy, unit, 10, 4, 4, 2, green, alpha);
            }

            case EMERALD -> {

                pixel(graphics, ox, oy, unit, 6, 1, 4, 2, light, alpha);
                pixel(graphics, ox, oy, unit, 3, 3, 10, 2, green, alpha);
                pixel(graphics, ox, oy, unit, 2, 5, 12, 5, 0xFF64A76A, alpha);
                pixel(graphics, ox, oy, unit, 4, 10, 8, 2, green, alpha);
                pixel(graphics, ox, oy, unit, 6, 12, 4, 2, dark, alpha);
                pixel(graphics, ox, oy, unit, 7, 4, 2, 6, light, alpha);
            }

            case BEEHIVE -> {

                pixel(graphics, ox, oy, unit, 4, 2, 8, 12, dark, alpha);
                pixel(graphics, ox, oy, unit, 5, 3, 6, 10, gold, alpha);
                pixel(graphics, ox, oy, unit, 4, 5, 8, 2, brown, alpha);
                pixel(graphics, ox, oy, unit, 4, 9, 8, 2, brown, alpha);
                pixel(graphics, ox, oy, unit, 7, 6, 2, 2, dark, alpha);
            }
        }
    }

    private static void pixel(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int unit,
            int pixelX,
            int pixelY,
            int pixelWidth,
            int pixelHeight,
            int color,
            float alpha
    ) {

        graphics.fill(
                x + pixelX * unit,
                y + pixelY * unit,
                x + (pixelX + pixelWidth) * unit,
                y + (pixelY + pixelHeight) * unit,
                OneBlockUiAnimations.multiplyAlpha(
                        color,
                        alpha
                )
        );
    }
}