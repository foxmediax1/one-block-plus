package net.foxmediax.oneblockplus.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class OneBlockPauseMenuScreen extends Screen {

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    private int sidePadding;
    private int buttonHeight;
    private int buttonGap;

    private float verticalScale;
    private float horizontalScale;

    public OneBlockPauseMenuScreen() {
        super(Component.translatable("one-block-plus.ui.pause.title"));
    }

    @Override
    protected void init() {

        verticalScale = clamp(
                (height - 28.0F) / 252.0F,
                0.58F,
                1.0F
        );

        horizontalScale = clamp(
                (width - 24.0F) / 354.0F,
                0.60F,
                1.0F
        );

        panelWidth = Math.min(
                Math.round(354.0F * horizontalScale),
                width - 24
        );

        panelHeight = Math.round(
                252.0F * verticalScale
        );

        panelX = (width - panelWidth) / 2;
        panelY = Math.max(
                8,
                (height - panelHeight) / 2
        );

        sidePadding = Math.max(
                12,
                Math.round(22.0F * horizontalScale)
        );

        buttonHeight = Math.max(
                22,
                Math.round(38.0F * verticalScale)
        );

        buttonGap = Math.max(
                4,
                Math.round(10.0F * verticalScale)
        );

        int buttonWidth =
                panelWidth - sidePadding * 2;

        int x = panelX + sidePadding;

        int y = panelY
                + Math.round(66.0F * verticalScale);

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

        y += buttonHeight + buttonGap;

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

        y += buttonHeight + buttonGap;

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

        int logoUnit =
                Math.max(3, Math.round(5.0F * verticalScale));

        OneBlockMenuPainter.drawPixelLogo(
                graphics,
                panelX + sidePadding,
                panelY + Math.round(20.0F * verticalScale),
                logoUnit
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.pause.title"),
                panelX + sidePadding + logoUnit * 2 + 10,
                panelY + Math.round(23.0F * verticalScale),
                0xFFE7EEDB,
                true
        );

        int lineY =
                panelY + Math.round(52.0F * verticalScale);

        graphics.fill(
                panelX + sidePadding,
                lineY,
                panelX + panelWidth - sidePadding,
                lineY + 1,
                0x805B7544
        );

        int lineTravel =
                Math.max(1, panelWidth - sidePadding * 2);

        int lineX =
                panelX + sidePadding
                        + Math.floorMod(
                        (int) (now / 12L),
                        lineTravel
                );

        graphics.fill(
                lineX,
                lineY,
                Math.min(
                        lineX + 12,
                        panelX + panelWidth - sidePadding
                ),
                lineY + 1,
                0xC0B5D58B
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.pause.subtitle"),
                panelX + sidePadding,
                panelY + panelHeight - Math.round(22.0F * verticalScale),
                0xFF81936F,
                false
        );
    }

    private static float clamp(
            float value,
            float min,
            float max
    ) {

        return Math.max(
                min,
                Math.min(max, value)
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