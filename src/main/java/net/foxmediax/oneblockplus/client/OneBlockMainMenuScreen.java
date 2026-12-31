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

    private int buttonX;
    private int buttonY;
    private int buttonWidth;
    private int buttonHeight;
    private int buttonGap;

    private int sidePadding;
    private int horizontalLogoScale;

    private float verticalScale;
    private boolean compactLayout;

    public OneBlockMainMenuScreen() {
        super(Component.literal("One Block+"));
    }

    @Override
    protected void init() {

        /*
         * Масштабируем размеры по доступной высоте.
         *
         * GUI Scale Minecraft уже учитывается через width/height:
         * эти значения являются реальными размерами интерфейса.
         */
        verticalScale = clamp(
                (height - 32.0F) / 270.0F,
                0.58F,
                1.0F
        );

        horizontalLogoScale = Math.round(
                clamp(
                        (width - 32.0F) / 332.0F,
                        0.58F,
                        1.0F
                ) * 1000.0F
        );

        float horizontalScale =
                horizontalLogoScale / 1000.0F;

        compactLayout =
                width < 820 || height < 520;

        sidePadding = Math.max(
                12,
                Math.round(20.0F * horizontalScale)
        );

        buttonWidth = Math.min(
                Math.round(292.0F * horizontalScale),
                Math.max(80, width - sidePadding * 2 - 16)
        );

        buttonHeight = Math.max(
                22,
                Math.round(38.0F * verticalScale)
        );

        buttonGap = Math.max(
                4,
                Math.round(9.0F * verticalScale)
        );

        panelWidth =
                buttonWidth + sidePadding * 2;

        panelHeight = Math.max(
                150,
                Math.round(270.0F * verticalScale)
        );

        /*
         * На широком экране панель располагается справа.
         * При небольшой ширине или высоте — по центру.
         */
        if (!compactLayout) {

            panelX = width
                    - panelWidth
                    - Math.round(42.0F * horizontalScale);

        } else {

            panelX = (width - panelWidth) / 2;
        }

        /*
         * Убираем прежнее смещение вниз.
         * Панель теперь строго центрируется по высоте.
         */
        panelY = Math.max(
                8,
                (height - panelHeight) / 2
        );

        buttonX = panelX + sidePadding;
        buttonY = panelY + Math.round(57.0F * verticalScale);

        createButtons();
    }

    private void createButtons() {

        int y = buttonY;

        addRenderableWidget(new OneBlockMenuButton(
                buttonX,
                y,
                buttonWidth,
                buttonHeight,
                Component.translatable("one-block-plus.ui.menu.singleplayer"),
                OneBlockMenuButton.Icon.GRASS,
                true,
                () -> minecraft.setScreen(
                        new OneBlockWorldSelectionScreen(this)
                )
        ));

        y += buttonHeight + buttonGap;

        addRenderableWidget(new OneBlockMenuButton(
                buttonX,
                y,
                buttonWidth,
                buttonHeight,
                Component.translatable("one-block-plus.ui.menu.multiplayer"),
                OneBlockMenuButton.Icon.COMPASS,
                false,
                () -> minecraft.setScreen(
                        new JoinMultiplayerScreen(this)
                )
        ));

        y += buttonHeight + buttonGap;

        addRenderableWidget(new OneBlockMenuButton(
                buttonX,
                y,
                buttonWidth,
                buttonHeight,
                Component.translatable("one-block-plus.ui.menu.settings"),
                OneBlockMenuButton.Icon.SETTINGS,
                false,
                () -> minecraft.setScreen(
                        new OneBlockSettingsScreen(this, false)
                )
        ));

        y += buttonHeight + buttonGap;

        addRenderableWidget(new OneBlockMenuButton(
                buttonX,
                y,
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

        if (!compactLayout) {
            drawHero(graphics, reveal);
        }

        drawNavigationPanel(graphics, reveal);
        drawFooter(graphics, reveal);
    }

    private void drawHero(
            GuiGraphicsExtractor graphics,
            float reveal
    ) {

        long now =
                OneBlockUiAnimations.nowMillis();

        float waveOne =
                (float) Math.sin(now / 570.0);

        float waveTwo =
                (float) Math.sin(now / 720.0 + 1.3);

        float waveThree =
                (float) Math.sin(now / 480.0 + 2.1);

        int heroX =
                Math.max(34, width / 10);

        int heroY =
                Math.max(82, height / 4);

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

        int titleY =
                heroY + 75;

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

        int blockY =
                titleY + 62;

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

        if (compactLayout) {

            int logoUnit =
                    Math.max(3, Math.round(4.0F * verticalScale));

            int headerX =
                    panelX + sidePadding;

            int headerY =
                    panelY + Math.round(10.0F * verticalScale);

            OneBlockMenuPainter.drawPixelLogo(
                    graphics,
                    headerX,
                    headerY,
                    logoUnit
            );

            graphics.text(
                    font,
                    Component.literal("ONE BLOCK+"),
                    headerX + logoUnit * 2 + 8,
                    headerY,
                    0xFFE8EFD9,
                    true
            );

            graphics.text(
                    font,
                    Component.translatable("one-block-plus.ui.main.navigation"),
                    headerX,
                    panelY + Math.round(29.0F * verticalScale),
                    0xFFB8CC9B,
                    true
            );

        } else {

            graphics.text(
                    font,
                    Component.translatable("one-block-plus.ui.main.navigation"),
                    panelX + sidePadding,
                    panelY + Math.round(17.0F * verticalScale),
                    0xFFB8CC9B,
                    true
            );

            graphics.text(
                    font,
                    Component.literal("01"),
                    panelX + panelWidth - Math.round(38.0F * verticalScale),
                    panelY + Math.round(17.0F * verticalScale),
                    0xFF718B55,
                    false
            );
        }

        int lineY =
                panelY + Math.round(45.0F * verticalScale);

        graphics.fill(
                panelX + sidePadding,
                lineY,
                panelX + panelWidth - sidePadding,
                lineY + 1,
                0x805B7544
        );

        /*
         * Медленно движущийся световой пиксель.
         */
        int travel =
                Math.max(1, panelWidth - sidePadding * 2);

        int sweepX =
                panelX + sidePadding
                        + Math.floorMod(
                        (int) (now / 9L),
                        travel
                );

        graphics.fill(
                sweepX,
                lineY,
                Math.min(
                        sweepX + 14,
                        panelX + panelWidth - sidePadding
                ),
                lineY + 1,
                0xB4B6D38A
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.main.navigation_hint"),
                panelX + sidePadding,
                panelY + panelHeight - Math.round(22.0F * verticalScale),
                0xFF7F916D,
                false
        );

        graphics.fill(
                panelX + sidePadding,
                panelY + panelHeight - Math.round(5.0F * verticalScale),
                panelX + panelWidth - sidePadding,
                panelY + panelHeight - Math.max(1, Math.round(4.0F * verticalScale)),
                0x705D7842
        );
    }

    private void drawFooter(
            GuiGraphicsExtractor graphics,
            float reveal
    ) {

        int footerY =
                height - Math.max(10, Math.round(17.0F * verticalScale));

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.main.footer_left"),
                12,
                footerY,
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
                footerY,
                OneBlockUiAnimations.multiplyAlpha(
                        0xFF879779,
                        0.45F + reveal * 0.55F
                ),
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
    public boolean shouldCloseOnEsc() {
        return false;
    }
}