package net.foxmediax.oneblockplus.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.ChatOptionsScreen;
import net.minecraft.client.gui.screens.options.LanguageSelectScreen;
import net.minecraft.client.gui.screens.options.SoundOptionsScreen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public final class OneBlockSettingsScreen extends Screen {

    private final Screen parent;
    private final boolean inGame;

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    private record SettingEntry(
            String translationKey,
            OneBlockMenuButton.Icon icon,
            Runnable action
    ) {
    }

    public OneBlockSettingsScreen(
            Screen parent,
            boolean inGame
    ) {

        super(Component.translatable("one-block-plus.ui.settings.title"));

        this.parent = parent;
        this.inGame = inGame;
    }

    @Override
    protected void init() {

        List<SettingEntry> entries =
                createEntries();

        int columns =
                width >= 600 ? 2 : 1;

        int rows =
                (int) Math.ceil(entries.size() / (double) columns);

        panelWidth =
                Math.min(610, width - 32);

        int buttonHeight = 38;
        int gapX = 12;
        int gapY = 10;

        int buttonWidth = columns == 2
                ? (panelWidth - 56) / 2
                : panelWidth - 44;

        panelHeight = 111
                + rows * buttonHeight
                + Math.max(0, rows - 1) * gapY
                + 48;

        panelHeight = Math.min(
                panelHeight,
                height - 28
        );

        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;

        int startX = panelX + 22;
        int startY = panelY + 72;

        for (int i = 0; i < entries.size(); i++) {

            SettingEntry entry =
                    entries.get(i);

            int row = i / columns;
            int column = i % columns;

            int x = startX
                    + column * (buttonWidth + gapX);

            int y = startY
                    + row * (buttonHeight + gapY);

            addRenderableWidget(new OneBlockMenuButton(
                    x,
                    y,
                    buttonWidth,
                    buttonHeight,
                    Component.translatable(entry.translationKey()),
                    entry.icon(),
                    false,
                    entry.action()
            ));
        }

        int backWidth =
                Math.min(230, panelWidth - 44);

        int backX =
                (width - backWidth) / 2;

        int backY =
                panelY + panelHeight - 43;

        addRenderableWidget(new OneBlockMenuButton(
                backX,
                backY,
                backWidth,
                34,
                Component.translatable("one-block-plus.ui.settings.back"),
                OneBlockMenuButton.Icon.BACK,
                true,
                this::onClose
        ));
    }

    private List<SettingEntry> createEntries() {

        List<SettingEntry> entries =
                new ArrayList<>();

        entries.add(new SettingEntry(
                "one-block-plus.ui.settings.video",
                OneBlockMenuButton.Icon.VIDEO,
                () -> minecraft.setScreen(
                        new VideoSettingsScreen(
                                this,
                                minecraft,
                                minecraft.options
                        )
                )
        ));

        entries.add(new SettingEntry(
                "one-block-plus.ui.settings.sound",
                OneBlockMenuButton.Icon.SOUND,
                () -> minecraft.setScreen(
                        new SoundOptionsScreen(
                                this,
                                minecraft.options
                        )
                )
        ));

        entries.add(new SettingEntry(
                "one-block-plus.ui.settings.controls",
                OneBlockMenuButton.Icon.CONTROLS,
                () -> minecraft.setScreen(
                        new KeyBindsScreen(
                                this,
                                minecraft.options
                        )
                )
        ));

        entries.add(new SettingEntry(
                "one-block-plus.ui.settings.language",
                OneBlockMenuButton.Icon.LANGUAGE,
                () -> minecraft.setScreen(
                        new LanguageSelectScreen(
                                this,
                                minecraft.options,
                                minecraft.getLanguageManager()
                        )
                )
        ));

        entries.add(new SettingEntry(
                "one-block-plus.ui.settings.accessibility",
                OneBlockMenuButton.Icon.ACCESSIBILITY,
                () -> minecraft.setScreen(
                        new AccessibilityOptionsScreen(
                                this,
                                minecraft.options
                        )
                )
        ));

        entries.add(new SettingEntry(
                "one-block-plus.ui.settings.chat",
                OneBlockMenuButton.Icon.CHAT,
                () -> minecraft.setScreen(
                        new ChatOptionsScreen(
                                this,
                                minecraft.options
                        )
                )
        ));

        return entries;
    }

    @Override
    public void extractBackground(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick
    ) {

        if (inGame) {
            extractBlurredBackground(graphics);
        } else {
            extractPanorama(graphics, partialTick);
        }

        graphics.fill(
                0,
                0,
                width,
                height,
                0xB8081209
        );

        long now =
                OneBlockUiAnimations.nowMillis();

        float pulse =
                (float) (
                        0.5
                                + 0.5 * Math.sin(now / 630.0)
                );

        int border =
                OneBlockUiAnimations.blend(
                        0xFF627F48,
                        0xFFA8C77B,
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

        OneBlockMenuPainter.drawPixelLogo(
                graphics,
                panelX + 24,
                panelY + 22,
                5
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.settings.title"),
                panelX + 63,
                panelY + 24,
                0xFFE7EEDB,
                true
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.settings.subtitle"),
                panelX + 25,
                panelY + 49,
                0xFF8DA177,
                false
        );

        graphics.fill(
                panelX + 22,
                panelY + 62,
                panelX + panelWidth - 22,
                panelY + 63,
                0x805B7544
        );

        /*
         * Световой импульс под заголовком.
         */
        int lineTravel =
                Math.max(1, panelWidth - 52);

        int lineX =
                panelX + 26
                        + Math.floorMod(
                        (int) (now / 11L),
                        lineTravel
                );

        graphics.fill(
                lineX,
                panelY + 62,
                Math.min(lineX + 16, panelX + panelWidth - 26),
                panelY + 63,
                0xB8B8D38B
        );
    }

    @Override
    public void onClose() {

        if (parent != null) {
            minecraft.setScreen(parent);
        } else {
            minecraft.setScreen(new OneBlockMainMenuScreen());
        }
    }
}