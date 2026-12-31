package net.foxmediax.oneblockplus.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;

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
                new ItemStack(Items.GRASS_BLOCK),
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
                new ItemStack(Items.COMPASS),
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
                new ItemStack(Items.REDSTONE_LAMP),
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
                new ItemStack(Items.OAK_DOOR),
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

        drawHero(graphics);
        drawNavigationPanel(graphics);
        drawFooter(graphics);
    }

    private void drawHero(
            GuiGraphicsExtractor graphics
    ) {

        boolean compact = width < 820;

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

        /*
         * На узком экране оставляем компактный логотип,
         * чтобы композиция не пересекалась с кнопками.
         */
        if (compact) {
            return;
        }

        int blockY = titleY + 62;

        OneBlockMenuPainter.drawVoxelBlock(
                graphics,
                heroX + 2,
                blockY + 5,
                76
        );

        OneBlockMenuPainter.drawVoxelBlock(
                graphics,
                heroX + 86,
                blockY + 27,
                51
        );

        OneBlockMenuPainter.drawVoxelBlock(
                graphics,
                heroX + 143,
                blockY + 43,
                35
        );

        graphics.fakeItem(
                new ItemStack(Items.DIAMOND_PICKAXE),
                heroX + 112,
                blockY - 5
        );

        graphics.fakeItem(
                new ItemStack(Items.EMERALD),
                heroX + 173,
                blockY + 4
        );

        graphics.fakeItem(
                new ItemStack(Items.BEEHIVE),
                heroX + 193,
                blockY + 56
        );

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
            GuiGraphicsExtractor graphics
    ) {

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
                0xFF526C3B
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

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.main.navigation"),
                panelX + 20,
                panelY + 17,
                0xFFB8CC9B,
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
    }

    private void drawFooter(
            GuiGraphicsExtractor graphics
    ) {

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.main.footer_left"),
                12,
                height - 17,
                0xFF879779,
                false
        );

        String version = "ONE BLOCK+";

        graphics.text(
                font,
                Component.literal(version),
                width - font.width(version) - 12,
                height - 17,
                0xFF879779,
                false
        );
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}