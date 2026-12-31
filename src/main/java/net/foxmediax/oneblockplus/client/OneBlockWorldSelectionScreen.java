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

        super.extractBackground(
                graphics,
                mouseX,
                mouseY,
                partialTick
        );

        graphics.fill(
                0,
                0,
                width,
                height,
                0x76081008
        );

        graphics.fill(
                10,
                40,
                width - 10,
                height - 35,
                0x68101D11
        );

        graphics.outline(
                10,
                40,
                width - 20,
                height - 75,
                0x925E7945
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                10,
                40,
                width - 20,
                height - 75
        );

        OneBlockMenuPainter.drawWorldSelectionChrome(
                graphics
        );
    }
}