package net.foxmediax.oneblockplus.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class OneBlockPauseMenuScreen extends Screen {

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public OneBlockPauseMenuScreen() {
        super(Component.translatable("one-block-plus.ui.pause.title"));
    }

    @Override
    protected void init() {

        panelWidth = Math.min(354, width - 32);
        panelHeight = 252;

        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;

        int buttonWidth = panelWidth - 44;
        int buttonHeight = 38;
        int x = panelX + 22;
        int y = panelY + 66;
        int gap = 10;

        addRenderableWidget(new OneBlockMenuButton(
                x,
                y,
                buttonWidth,
                buttonHeight,
                Component.translatable("one-block-plus.ui.pause.resume"),
                OneBlockMenuButton.Icon.RESUME,
                true,
                () -> minecraft.setScreen(null)
        ));

        y += buttonHeight + gap;

        addRenderableWidget(new OneBlockMenuButton(
                x,
                y,
                buttonWidth,
                buttonHeight,
                Component.translatable("one-block-plus.ui.menu.settings"),
                OneBlockMenuButton.Icon.SETTINGS,
                false,
                () -> minecraft.setScreen(
                        new OneBlockSettingsScreen(this, true)
                )
        ));

        y += buttonHeight + gap;

        addRenderableWidget(new OneBlockMenuButton(
                x,
                y,
                buttonWidth,
                buttonHeight,
                Component.translatable("one-block-plus.ui.pause.save_quit"),
                OneBlockMenuButton.Icon.SAVE,
                false,
                minecraft::disconnectWithSavingScreen
        ));
    }

    @Override
    public void extractBackground(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        extractBlurredBackground(graphics);

        graphics.fill(
                0,
                0,
                width,
                height,
                0xA9081209
        );

        long now =
                OneBlockUiAnimations.nowMillis();

        float pulse =
                (float) (
                        0.5
                                + 0.5 * Math.sin(now / 580.0)
                );

        int border =
                OneBlockUiAnimations.blend(
                        0xFF526C3B,
                        0xFFA8C77B,
                        pulse * 0.5F
                );

        graphics.fill(
                panelX,
                panelY,
                panelX + panelWidth,
                panelY + panelHeight,
                0xE50A130B
        );

        graphics.outline(
                panelX,
                panelY,
                panelWidth,
                panelHeight,
                border
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                panelX,
                panelY,
                panelWidth,
                panelHeight
        );

        OneBlockMenuPainter.drawPixelLogo(
                graphics,
                panelX + 25,
                panelY + 20,
                5
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.pause.title"),
                panelX + 65,
                panelY + 23,
                0xFFE7EEDB,
                true
        );

        graphics.fill(
                panelX + 22,
                panelY + 52,
                panelX + panelWidth - 22,
                panelY + 53,
                0x805B7544
        );

        /*
         * Анимированная линия под заголовком.
         */
        int lineWidth =
                Math.max(1, panelWidth - 44);

        int lineX =
                panelX + 22
                        + Math.floorMod(
                        (int) (now / 12L),
                        lineWidth
                );

        graphics.fill(
                lineX,
                panelY + 52,
                Math.min(lineX + 12, panelX + panelWidth - 22),
                panelY + 53,
                0xC0B5D58B
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.pause.subtitle"),
                panelX + 23,
                panelY + panelHeight - 22,
                0xFF81936F,
                false
        );
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(null);
    }
}