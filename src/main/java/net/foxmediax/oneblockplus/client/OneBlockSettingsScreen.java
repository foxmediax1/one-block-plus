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

    private int sidePadding;
    private int buttonHeight;
    private int buttonGapX;
    private int buttonGapY;
    private int backHeight;

    private float verticalScale;
    private float horizontalScale;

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
                width >= 600 && height >= 320 ? 2 : 1;

        int rows =
                (int) Math.ceil(entries.size() / (double) columns);

        float baseHeight =
                111.0F
                        + rows * 38.0F
                        + Math.max(0, rows - 1) * 10.0F
                        + 48.0F;

        verticalScale = clamp(
                (height - 24.0F) / baseHeight,
                0.42F,
                1.0F
        );

        horizontalScale = clamp(
                (width - 24.0F) / 610.0F,
                0.52F,
                1.0F
        );

        panelWidth = Math.min(
                610,
                width - 24
        );

        sidePadding = Math.max(
                12,
                Math.round(22.0F * horizontalScale)
        );

        buttonHeight = Math.max(
                22,
                Math.round(38.0F * verticalScale)
        );

        buttonGapX = Math.max(
                6,
                Math.round(12.0F * horizontalScale)
        );

        buttonGapY = Math.max(
                4,
                Math.round(10.0F * verticalScale)
        );

        backHeight = Math.max(
                22,
                Math.round(34.0F * verticalScale)
        );

        int headerHeight =
                Math.round(111.0F * verticalScale);

        int footerHeight =
                Math.round(48.0F * verticalScale);

        panelHeight =
                headerHeight
                        + rows * buttonHeight
                        + Math.max(0, rows - 1) * buttonGapY
                        + footerHeight;

        panelX =
                (width - panelWidth) / 2;

        panelY = Math.max(
                8,
                (height - panelHeight) / 2
        );

        int buttonWidth;

        if (columns == 2) {

            buttonWidth =
                    (panelWidth - sidePadding * 2 - buttonGapX) / 2;

        } else {

            buttonWidth =
                    panelWidth - sidePadding * 2;
        }

        int startX =
                panelX + sidePadding;

        int startY =
                panelY + Math.round(72.0F * verticalScale);

        for (int i = 0; i < entries.size(); i++) {

            SettingEntry entry =
                    entries.get(i);

            int row = i / columns;
            int column = i % columns;

            int x = startX
                    + column * (buttonWidth + buttonGapX);

            int y = startY
                    + row * (buttonHeight + buttonGapY);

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
                Math.min(
                        Math.round(230.0F * horizontalScale),
                        panelWidth - sidePadding * 2
                );

        int backX =
                (width - backWidth) / 2;

        int backY =
                panelY
                        + panelHeight
                        - Math.round(43.0F * verticalScale);

        addRenderableWidget(new OneBlockMenuButton(
                backX,
                backY,
                backWidth,
                backHeight,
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

        int logoUnit =
                Math.max(3, Math.round(5.0F * verticalScale));

        OneBlockMenuPainter.drawPixelLogo(
                graphics,
                panelX + sidePadding,
                panelY + Math.round(22.0F * verticalScale),
                logoUnit
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.settings.title"),
                panelX + sidePadding + logoUnit * 2 + 10,
                panelY + Math.round(24.0F * verticalScale),
                0xFFE7EEDB,
                true
        );

        graphics.text(
                font,
                Component.translatable("one-block-plus.ui.settings.subtitle"),
                panelX + sidePadding,
                panelY + Math.round(49.0F * verticalScale),
                0xFF8DA177,
                false
        );

        int lineY =
                panelY + Math.round(62.0F * verticalScale);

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
                        (int) (now / 11L),
                        lineTravel
                );

        graphics.fill(
                lineX,
                lineY,
                Math.min(
                        lineX + 16,
                        panelX + panelWidth - sidePadding
                ),
                lineY + 1,
                0xB8B8D38B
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
    public void onClose() {

        if (parent != null) {
            minecraft.setScreen(parent);
        } else {
            minecraft.setScreen(new OneBlockMainMenuScreen());
        }
    }
}