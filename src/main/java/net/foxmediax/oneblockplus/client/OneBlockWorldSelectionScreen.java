package net.foxmediax.oneblockplus.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

public final class OneBlockWorldSelectionScreen extends SelectWorldScreen {

    public OneBlockWorldSelectionScreen(Screen parent) {
        super(parent);
    }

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

        int marginX =
                clamp(width / 80, 8, 14);

        int top =
                clamp(height / 10, 24, 42);

        int bottom =
                clamp(height / 14, 20, 36);

        int panelWidth =
                Math.max(1, width - marginX * 2);

        int panelHeight =
                Math.max(1, height - top - bottom);

        graphics.fill(
                marginX,
                top,
                marginX + panelWidth,
                top + panelHeight,
                0x58101D11
        );

        graphics.outline(
                marginX,
                top,
                panelWidth,
                panelHeight,
                0x925E7945
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                marginX,
                top,
                panelWidth,
                panelHeight
        );

        OneBlockMenuPainter.drawWorldSelectionChrome(
                graphics
        );
    }

    private static int clamp(
            int value,
            int min,
            int max
    ) {

        return Math.max(
                min,
                Math.min(max, value)
        );
    }
}