package net.foxmediax.oneblockplus.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;

public final class OneBlockMainMenuScreen extends Screen {

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    public OneBlockMainMenuScreen() {
        super(Component.literal("One Block+"));
    }

    @Override
    protected void init() {

        int buttonWidth = Math.min(292, width - 44);
        int buttonHeight = 38;
        int gap = 9;

        panelWidth = buttonWidth + 40;
        panelHeight = 270;

        panelX = width >= 820
                ? width - panelWidth - 42
                : (width - panelWidth) / 2;

        panelY = Math.max(
                28,
                (height - panelHeight) / 2 + 20
        );

        int buttonX = panelX + 20;
        int buttonY = panelY + 57;

        addRenderableWidget(new OneBlockMenuButton(
                buttonX,
                buttonY,
                buttonWidth,
                buttonHeight,
                Component.translatable("one-block-plus.ui.menu.singleplayer"),
                OneBlockMenuButton.Icon.GRASS,
                true,
                () -> minecraft.setScreen(
                        new OneBlockWorldSelectionScreen(this)
                )
        ));

        buttonY += buttonHeight + gap;

        addRenderableWidget(new OneBlockMenuButton(
                buttonX,
                buttonY,
                buttonWidth,
                buttonHeight,
                Component.translatable("one-block-plus.ui.menu.multiplayer"),
                OneBlockMenuButton.Icon.COMPASS,
                false,
                () -> minecraft.setScreen(
                        new JoinMultiplayerScreen(this)
                )
        ));

        buttonY += buttonHeight + gap;

        addRenderableWidget(new OneBlockMenuButton(
                buttonX,
                buttonY,
                buttonWidth,
                buttonHeight,
                Component.translatable("one-block-plus.ui.menu.settings"),
                OneBlockMenuButton.Icon.SETTINGS,
                false,
                () -> minecraft.setScreen(
                        new OneBlockSettingsScreen(this, false)
                )
        ));

        buttonY += buttonHeight + gap;

        addRenderableWidget(new OneBlockMenuButton(
                buttonX,
                buttonY,
                buttonWidth,
                buttonHeight,
                Component.translatable("one-block-plus.ui.menu.quit"),
                OneBlockMenuButton.Icon.EXIT,
                false,
                minecraft::close
        ));
    }

    @Override
    public void extractBackground(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        extractPanorama(graphics, partialTick);

        graphics.fill(
                0,
                0,
                width,
                height,
                0xB8071008
        );

        graphics.fillGradient(
                0,
                height / 3,
                width,
                height,
                0x00070C06,
                0xDA050806
        );

        float reveal =
                OneBlockUiAnimations.progress(this);

        drawHero(graphics, reveal);
        drawNavigationPanel(graphics, reveal);
        drawFooter(graphics, reveal);
    }

    private void drawHero(
            GuiGraphicsExtractor graphics,
            float reveal
    ) {

        boolean compact = width < 820;

        long now =
                OneBlockUiAnimations.nowMillis();

        float waveOne =
                (float) Math.sin(now / 570.0);

        float waveTwo =
                (float) Math.sin(now / 720.0 + 1.3);

        float waveThree =
                (float) Math.sin(now / 480.0 + 2.1);

        int heroX = compact
                ? Math.max(18, width / 2 - 100)
                : Math.max(34, width / 10);

        int heroY = compact
                ? 28
                : Math.max(82, height / 4);

        OneBlockMenuPainter.drawPixelLogo(
                graphics,
                heroX,
                heroY,
                8
        );

        graphics.text(
                font,
                Component.literal("ONE BLOCK+"),
                heroX + 48,
                heroY + 1,
                0xFFF0F5E6,
                true
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.main.edition"),
                heroX + 49,
                heroY + 16,
                0xFFA5BF7F,
                false
        );

        int titleY = heroY + 75;

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.main.title"),
                heroX,
                titleY,
                0xFFE8EFD9,
                true
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.main.subtitle"),
                heroX,
                titleY + 19,
                0xFF9BAA86,
                false
        );

        if (compact) {
            return;
        }

        int blockY = titleY + 62;

        OneBlockMenuPainter.drawVoxelBlock(
                graphics,
                heroX + 2,
                blockY + 5 + Math.round(waveOne * 3),
                76
        );

        OneBlockMenuPainter.drawVoxelBlock(
                graphics,
                heroX + 86,
                blockY + 27 + Math.round(waveTwo * 4),
                51
        );

        OneBlockMenuPainter.drawVoxelBlock(
                graphics,
                heroX + 143,
                blockY + 43 + Math.round(waveThree * 3),
                35
        );

        OneBlockMenuButton.drawIcon(
                graphics,
                OneBlockMenuButton.Icon.PICKAXE,
                heroX + 112,
                blockY - 5 + Math.round(waveTwo * 3),
                30,
                reveal
        );

        OneBlockMenuButton.drawIcon(
                graphics,
                OneBlockMenuButton.Icon.EMERALD,
                heroX + 173,
                blockY + 4 + Math.round(waveOne * 4),
                24,
                reveal
        );

        OneBlockMenuButton.drawIcon(
                graphics,
                OneBlockMenuButton.Icon.BEEHIVE,
                heroX + 193,
                blockY + 56 + Math.round(waveThree * 3),
                22,
                reveal
        );

        /*
         * Декоративные мерцающие пиксели.
         */
        for (int i = 0; i < 7; i++) {

            float phase =
                    (float) Math.sin(now / 300.0 + i * 1.7);

            int px =
                    heroX + 18 + i * 27;

            int py =
                    blockY + 12 + Math.round(phase * 9.0F);

            graphics.fill(
                    px,
                    py,
                    px + 2,
                    py + 2,
                    0x8FA6C879
            );
        }

        graphics.fill(
                heroX,
                blockY + 111,
                heroX + 210,
                blockY + 112,
                0x8B78965A
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.main.description"),
                heroX,
                blockY + 125,
                0xFFB2BEA0,
                false
        );
    }

    private void drawNavigationPanel(
            GuiGraphicsExtractor graphics,
            float reveal
    ) {

        long now =
                OneBlockUiAnimations.nowMillis();

        float pulse =
                (float) (
                        0.5
                                + 0.5 * Math.sin(now / 650.0)
                );

        int border =
                OneBlockUiAnimations.blend(
                        0xFF526C3B,
                        0xFF9AB875,
                        pulse * 0.45F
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

        graphics.fill(
                panelX + 18,
                panelY + 39,
                panelX + panelWidth - 18,
                panelY + 40,
                0x805B7544
        );

        /*
         * Движущаяся световая полоса.
         */
        int travel =
                Math.max(1, panelWidth - 44);

        int sweepX =
                panelX + 22
                        + Math.floorMod(
                        (int) (now / 9L),
                        travel
                );

        graphics.fill(
                sweepX,
                panelY + 39,
                Math.min(sweepX + 14, panelX + panelWidth - 18),
                panelY + 40,
                0xB4B6D38A
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.main.navigation"),
                panelX + 20,
                panelY + 17,
                OneBlockUiAnimations.multiplyAlpha(
                        0xFFB8CC9B,
                        0.55F + reveal * 0.45F
                ),
                true
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.main.navigation_hint"),
                panelX + 20,
                panelY + panelHeight - 22,
                0xFF7F916D,
                false
        );

        graphics.text(
                font,
                Component.literal("01"),
                panelX + panelWidth - 38,
                panelY + 17,
                0xFF718B55,
                false
        );

        /*
         * Акцентная линия внизу панели.
         */
        graphics.fill(
                panelX + 20,
                panelY + panelHeight - 5,
                panelX + panelWidth - 20,
                panelY + panelHeight - 4,
                0x705D7842
        );
    }

    private void drawFooter(
            GuiGraphicsExtractor graphics,
            float reveal
    ) {

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.main.footer_left"),
                12,
                height - 17,
                OneBlockUiAnimations.multiplyAlpha(
                        0xFF879779,
                        0.45F + reveal * 0.55F
                ),
                false
        );

        String version = "ONE BLOCK+";

        graphics.text(
                font,
                Component.literal(version),
                width - font.width(version) - 12,
                height - 17,
                OneBlockUiAnimations.multiplyAlpha(
                        0xFF879779,
                        0.45F + reveal * 0.55F
                ),
                false
        );
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}