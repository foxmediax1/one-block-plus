package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.screens.Screen;

public final class OneBlockOptionButtonRenderer {

    private OneBlockOptionButtonRenderer() {
    }

    /**
     * Проверяет, относится ли экран к настройкам Minecraft.
     */
    public static boolean shouldStyleSettingsScreen(Screen screen) {

        if (screen == null) {
            return false;
        }

        String name = screen.getClass().getSimpleName();

        return switch (name) {
            case "VideoSettingsScreen",
                 "SoundOptionsScreen",
                 "KeyBindsScreen",
                 "LanguageSelectScreen",
                 "AccessibilityOptionsScreen",
                 "ChatOptionsScreen",
                 "MouseSettingsScreen",
                 "SkinCustomizationScreen",
                 "TelemetryInfoScreen" -> true;

            default -> name.endsWith("OptionsScreen")
                    || name.endsWith("ControlsScreen")
                    || name.endsWith("CustomizationScreen");
        };
    }

    public static boolean shouldReplaceVanillaRendering(
            AbstractButton button
    ) {

        if (button == null || !button.visible) {
            return false;
        }

        Screen screen = Minecraft.getInstance().screen;

        return shouldStyleSettingsScreen(screen)
                && button.getWidth() >= 40
                && button.getHeight() >= 14;
    }

    /**
     * Полностью заменяет стандартную серую кнопку
     * на фирменную кнопку One Block+.
     */
    public static void render(
            AbstractButton button,
            GuiGraphicsExtractor graphics
    ) {

        if (!shouldReplaceVanillaRendering(button)) {
            return;
        }

        Minecraft client = Minecraft.getInstance();

        int x = button.getX();
        int y = button.getY();

        int width = button.getWidth();
        int height = button.getHeight();

        float alpha = button.getAlpha();

        boolean active = button.isActive();
        boolean highlighted = button.isHoveredOrFocused();

        long now = OneBlockUiAnimations.nowMillis();

        float pulse = highlighted
                ? (float) (
                0.5D + 0.5D * Math.sin(now / 150.0D)
        )
                : 0.0F;

        /*
         * Цвета состояния.
         */
        int background;
        int border;
        int accent;
        int textColor;

        if (!active) {

            background = 0xC70C130D;
            border = 0xFF354331;
            accent = 0xFF45543A;
            textColor = 0xFF7E8977;

        } else if (highlighted) {

            background = OneBlockUiAnimations.blend(
                    0xE51B2D18,
                    0xEF304A25,
                    pulse
            );

            border = OneBlockUiAnimations.blend(
                    0xFF789956,
                    0xFFD8EBA9,
                    pulse
            );

            accent = OneBlockUiAnimations.blend(
                    0xFF91B568,
                    0xFFE0F3B9,
                    pulse
            );

            textColor = 0xFFFFFFFF;

        } else {

            background = 0xE50D190F;
            border = 0xFF526B3C;
            accent = 0xFF789956;
            textColor = 0xFFE4ECD9;
        }

        /*
         * Тень.
         */
        graphics.fill(
                x + 1,
                y + 2,
                x + width + 1,
                y + height + 2,
                OneBlockUiAnimations.multiplyAlpha(
                        0x70000000,
                        alpha
                )
        );

        /*
         * Основная поверхность.
         */
        graphics.fill(
                x,
                y,
                x + width,
                y + height,
                color(background, alpha)
        );

        /*
         * Внешний контур.
         */
        graphics.outline(
                x,
                y,
                width,
                height,
                color(border, alpha)
        );

        /*
         * Левая фирменная полоса.
         */
        graphics.fill(
                x + 1,
                y + 3,
                x + 4,
                y + height - 3,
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
                                ? 0xFF9ABD70
                                : 0xFF354A31,
                        alpha
                )
        );

        /*
         * Нижняя декоративная линия.
         */
        graphics.fill(
                x + 5,
                y + height - 2,
                x + width - 2,
                y + height - 1,
                color(
                        highlighted
                                ? 0xFF8DAE65
                                : 0xFF394D34,
                        alpha
                )
        );

        /*
         * Текст настройки.
         *
         * Сохраняем оригинальное сообщение Minecraft:
         * название параметра и его текущее значение.
         */
        int textWidth =
                client.font.width(button.getMessage());

        int textX =
                x + Math.max(
                        8,
                        (width - textWidth) / 2
                );

        int textY =
                y + Math.max(
                        2,
                        (height - 8) / 2
                );

        graphics.text(
                client.font,
                button.getMessage(),
                textX,
                textY,
                color(textColor, alpha),
                true
        );

        /*
         * Дополнительный акцент при наведении.
         */
        if (highlighted && active) {

            int glowWidth =
                    Math.max(
                            2,
                            Math.round(3.0F + pulse * 2.0F)
                    );

            graphics.fill(
                    x + 5,
                    y + 3,
                    x + 5 + glowWidth,
                    y + height - 3,
                    color(0x709FCB70, alpha)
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