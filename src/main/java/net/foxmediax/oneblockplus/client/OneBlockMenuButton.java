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

        this.icon = icon == null ? Icon.GRASS : icon;
        this.featured = featured;
        this.action = action;
    }

    @Override
    protected void extractContents(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        int x = getX();
        int y = getY();
        int right = x + getWidth();
        int bottom = y + getHeight();

        boolean highlighted = isHoveredOrFocused();

        int background;
        int border;
        int accent;
        int textColor;

        if (!isActive()) {

            background = 0xB20B110A;
            border = 0xFF3C4934;
            accent = 0xFF45543A;
            textColor = 0xFF77836D;

        } else if (highlighted) {

            background = 0xF02E4827;
            border = 0xFFB6D18A;
            accent = 0xFFD0E7A8;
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

        graphics.fill(
                x,
                y,
                right,
                bottom,
                background
        );

        graphics.fill(
                x,
                y,
                x + 4,
                bottom,
                accent
        );

        graphics.fill(
                x + 4,
                y,
                right,
                y + 1,
                border
        );

        graphics.fill(
                x + 4,
                bottom - 1,
                right,
                bottom,
                border
        );

        graphics.fill(
                x,
                y,
                x + 1,
                bottom,
                border
        );

        graphics.fill(
                right - 1,
                y,
                right,
                bottom,
                border
        );

        drawIcon(
                graphics,
                icon,
                x + 12,
                y + (getHeight() - 16) / 2,
                isActive() ? 0xFFD4E7B5 : 0xFF75816C
        );

        graphics.text(
                Minecraft.getInstance().font,
                getMessage(),
                x + 36,
                y + (getHeight() - 8) / 2,
                textColor,
                true
        );

        graphics.text(
                Minecraft.getInstance().font,
                Component.literal(">"),
                right - 16,
                y + (getHeight() - 8) / 2,
                highlighted
                        ? 0xFFD8EFAE
                        : 0xFF91AC72,
                true
        );

        if (highlighted && isActive()) {

            graphics.fill(
                    x + 5,
                    bottom - 2,
                    right - 5,
                    bottom - 1,
                    0xFFD4ECA5
            );
        }
    }

    /*
     * ==============================================
     * РИСОВАНИЕ ПИКСЕЛЬНЫХ ИКОНОК
     * ==============================================
     */

    public static void drawIcon(
            GuiGraphicsExtractor graphics,
            Icon icon,
            int x,
            int y,
            int color
    ) {

        if (icon == null) {
            return;
        }

        switch (icon) {

            case GRASS -> drawGrass(
                    graphics, x, y
            );

            case COMPASS -> drawCompass(
                    graphics, x, y, color
            );

            case SETTINGS -> drawSettings(
                    graphics, x, y, color
            );

            case EXIT -> drawDoor(
                    graphics, x, y, color
            );

            case RESUME -> drawPlay(
                    graphics, x, y, color
            );

            case SAVE -> drawChest(
                    graphics, x, y, color
            );

            case VIDEO -> drawMonitor(
                    graphics, x, y, color
            );

            case SOUND -> drawSound(
                    graphics, x, y, color
            );

            case CONTROLS -> drawLever(
                    graphics, x, y, color
            );

            case LANGUAGE -> drawBook(
                    graphics, x, y, color
            );

            case ACCESSIBILITY -> drawAccessibility(
                    graphics, x, y, color
            );

            case CHAT -> drawChat(
                    graphics, x, y, color
            );

            case BACK -> drawBack(
                    graphics, x, y, color
            );

            case PICKAXE -> drawPickaxe(
                    graphics, x, y
            );

            case EMERALD -> drawEmerald(
                    graphics, x, y
            );

            case BEEHIVE -> drawBeehive(
                    graphics, x, y
            );
        }
    }

    private static void drawGrass(
            GuiGraphicsExtractor g,
            int x,
            int y
    ) {

        g.fill(x + 1, y + 2, x + 15, y + 15, 0xFF493321);
        g.fill(x + 1, y + 2, x + 15, y + 7, 0xFF83A94D);
        g.fill(x + 1, y + 7, x + 15, y + 9, 0xFF537638);

        g.fill(x + 3, y + 10, x + 6, y + 12, 0xFF785234);
        g.fill(x + 10, y + 11, x + 13, y + 13, 0xFF785234);
        g.fill(x + 4, y + 3, x + 7, y + 5, 0xFFB7D77C);

        g.outline(x + 1, y + 2, 14, 13, 0xFF29351F);
    }

    private static void drawCompass(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int color
    ) {

        g.outline(x + 2, y + 2, 12, 12, color);
        g.fill(x + 7, y + 3, x + 9, y + 13, 0xFF758B68);
        g.fill(x + 5, y + 5, x + 11, y + 7, 0xFF758B68);

        g.fill(x + 8, y + 3, x + 10, y + 8, 0xFFE1D59B);
        g.fill(x + 6, y + 8, x + 9, y + 13, 0xFFBE6A58);
        g.fill(x + 7, y + 7, x + 9, y + 9, color);
    }

    private static void drawSettings(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int color
    ) {

        g.fill(x + 5, y + 1, x + 11, y + 4, color);
        g.fill(x + 5, y + 12, x + 11, y + 15, color);
        g.fill(x + 1, y + 5, x + 4, y + 11, color);
        g.fill(x + 12, y + 5, x + 15, y + 11, color);

        g.fill(x + 3, y + 3, x + 13, y + 13, color);
        g.fill(x + 5, y + 5, x + 11, y + 11, 0xFF263B20);
        g.fill(x + 7, y + 7, x + 9, y + 9, color);
    }

    private static void drawDoor(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int color
    ) {

        g.fill(x + 3, y + 1, x + 13, y + 15, 0xFF59402A);
        g.fill(x + 5, y + 3, x + 11, y + 15, 0xFF9A7045);
        g.fill(x + 9, y + 8, x + 11, y + 10, color);
        g.outline(x + 3, y + 1, 10, 14, 0xFF2A251B);
    }

    private static void drawPlay(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int color
    ) {

        g.fill(x + 4, y + 2, x + 7, y + 14, color);
        g.fill(x + 7, y + 4, x + 10, y + 12, color);
        g.fill(x + 10, y + 6, x + 13, y + 10, color);
    }

    private static void drawChest(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int color
    ) {

        g.fill(x + 1, y + 5, x + 15, y + 14, 0xFF855D35);
        g.fill(x + 1, y + 3, x + 15, y + 7, 0xFFC28D4D);
        g.fill(x + 7, y + 7, x + 9, y + 12, color);
        g.outline(x + 1, y + 3, 14, 11, 0xFF38271C);
    }

    private static void drawMonitor(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int color
    ) {

        g.fill(x + 1, y + 2, x + 15, y + 11, 0xFF374A36);
        g.outline(x + 1, y + 2, 14, 9, color);

        g.fill(x + 7, y + 11, x + 9, y + 14, color);
        g.fill(x + 4, y + 14, x + 12, y + 15, color);
        g.fill(x + 4, y + 5, x + 12, y + 8, 0xFF88AA65);
    }

    private static void drawSound(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int color
    ) {

        g.fill(x + 1, y + 6, x + 5, y + 10, color);
        g.fill(x + 5, y + 4, x + 8, y + 12, color);
        g.fill(x + 8, y + 2, x + 10, y + 14, color);

        g.fill(x + 11, y + 4, x + 13, y + 6, color);
        g.fill(x + 13, y + 6, x + 15, y + 10, color);
        g.fill(x + 11, y + 10, x + 13, y + 12, color);
    }

    private static void drawLever(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int color
    ) {

        g.fill(x + 2, y + 12, x + 14, y + 15, 0xFF8C7351);
        g.fill(x + 7, y + 6, x + 9, y + 13, color);
        g.fill(x + 5, y + 2, x + 11, y + 8, 0xFFA9B9A0);
        g.outline(x + 5, y + 2, 6, 6, 0xFF34432B);
    }

    private static void drawBook(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int color
    ) {

        g.fill(x + 2, y + 2, x + 8, y + 14, 0xFF789A5A);
        g.fill(x + 8, y + 2, x + 14, y + 14, 0xFFB6CA8B);
        g.fill(x + 7, y + 2, x + 9, y + 14, 0xFF4F663C);

        g.fill(x + 3, y + 5, x + 7, y + 6, color);
        g.fill(x + 10, y + 5, x + 13, y + 6, color);
        g.outline(x + 2, y + 2, 12, 12, 0xFF34432B);
    }

    private static void drawAccessibility(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int color
    ) {

        g.fill(x + 7, y + 1, x + 9, y + 15, color);
        g.fill(x + 1, y + 7, x + 15, y + 9, color);
        g.fill(x + 4, y + 4, x + 6, y + 6, color);
        g.fill(x + 10, y + 4, x + 12, y + 6, color);
    }

    private static void drawChat(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int color
    ) {

        g.fill(x + 1, y + 2, x + 15, y + 11, 0xFF67864E);
        g.fill(x + 3, y + 11, x + 6, y + 14, 0xFF67864E);

        g.fill(x + 4, y + 5, x + 6, y + 7, color);
        g.fill(x + 8, y + 5, x + 10, y + 7, color);
        g.fill(x + 12, y + 5, x + 14, y + 7, color);
    }

    private static void drawBack(
            GuiGraphicsExtractor g,
            int x,
            int y,
            int color
    ) {

        g.fill(x + 2, y + 7, x + 12, y + 9, color);
        g.fill(x + 2, y + 7, x + 7, y + 3, color);
        g.fill(x + 2, y + 9, x + 7, y + 13, color);
    }

    private static void drawPickaxe(
            GuiGraphicsExtractor g,
            int x,
            int y
    ) {

        g.fill(x + 1, y + 3, x + 15, y + 6, 0xFFB8C6D4);
        g.fill(x + 3, y + 1, x + 7, y + 4, 0xFFB8C6D4);
        g.fill(x + 9, y + 4, x + 12, y + 7, 0xFFB8C6D4);

        g.fill(x + 7, y + 5, x + 9, y + 9, 0xFF8C6846);
        g.fill(x + 6, y + 8, x + 8, y + 12, 0xFF8C6846);
        g.fill(x + 5, y + 11, x + 7, y + 15, 0xFF8C6846);
    }

    private static void drawEmerald(
            GuiGraphicsExtractor g,
            int x,
            int y
    ) {

        g.fill(x + 5, y + 1, x + 11, y + 3, 0xFF9CE5A1);
        g.fill(x + 3, y + 3, x + 13, y + 12, 0xFF42A85C);
        g.fill(x + 5, y + 12, x + 11, y + 15, 0xFF267B45);

        g.fill(x + 5, y + 4, x + 8, y + 7, 0xFFB6F1B3);
        g.fill(x + 9, y + 8, x + 11, y + 11, 0xFF318B4C);
    }

    private static void drawBeehive(
            GuiGraphicsExtractor g,
            int x,
            int y
    ) {

        g.fill(x + 2, y + 2, x + 14, y + 14, 0xFFC69B50);
        g.fill(x + 2, y + 4, x + 14, y + 6, 0xFF80552F);
        g.fill(x + 2, y + 9, x + 14, y + 11, 0xFF80552F);

        g.fill(x + 7, y + 7, x + 9, y + 9, 0xFF392A20);
        g.outline(x + 2, y + 2, 12, 12, 0xFF3C2B1B);
    }

    /*
     * ==============================================
     * ВВОД
     * ==============================================
     */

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
}