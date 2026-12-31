package net.foxmediax.oneblockplus.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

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

        int margin =
                18;

        int headerY =
                14;

        int headerHeight =
                56;

        int panelY =
                78;

        int footerY =
                height - 27;

        /*
         * Общая затемнённая подложка.
         */
        graphics.fill(
                0,
                0,
                width,
                height,
                0x60061009
        );

        /*
         * Верхняя панель.
         */
        graphics.fill(
                margin,
                headerY,
                width - margin,
                headerY + headerHeight,
                0xE50A160F
        );

        graphics.outline(
                margin,
                headerY,
                width - margin * 2,
                headerHeight,
                0xFF627F48
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                margin,
                headerY,
                width - margin * 2,
                headerHeight
        );

        OneBlockMenuPainter.drawPixelLogo(
                graphics,
                margin + 16,
                headerY + 18,
                6
        );

        graphics.text(
                font,
                Component.literal("МИРЫ"),
                margin + 48,
                headerY + 13,
                0xFFE8EFD9,
                true
        );

        graphics.text(
                font,
                Component.literal("Архив сохранений One Block+"),
                margin + 48,
                headerY + 29,
                0xFFA4B98A,
                false
        );

        String edition =
                "ONE BLOCK+";

        graphics.text(
                font,
                Component.literal(edition),
                width - margin - 18 - font.width(edition),
                headerY + 23,
                0xFF829B68,
                true
        );

        /*
         * Основная область списка миров.
         */
        int panelWidth =
                Math.max(1, width - margin * 2);

        int panelHeight =
                Math.max(
                        1,
                        footerY - panelY - 8
                );

        graphics.fill(
                margin,
                panelY,
                margin + panelWidth,
                panelY + panelHeight,
                0x9D07120B
        );

        graphics.outline(
                margin,
                panelY,
                panelWidth,
                panelHeight,
                0x925E7945
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                margin,
                panelY,
                panelWidth,
                panelHeight
        );

        /*
         * Заголовок списка.
         */
        graphics.text(
                font,
                Component.literal("СОХРАНЁННЫЕ МИРЫ"),
                margin + 16,
                panelY + 7,
                0xFFB9CC9D,
                true
        );

        /*
         * Декоративная линия под заголовком.
         */
        int dividerY =
                panelY + 23;

        graphics.fill(
                margin + 14,
                dividerY,
                margin + panelWidth - 14,
                dividerY + 1,
                0x805B7544
        );

        long now =
                OneBlockUiAnimations.nowMillis();

        int lineTravel =
                Math.max(1, panelWidth - 28);

        int lineX =
                margin + 14
                        + Math.floorMod(
                        (int) (now / 12L),
                        lineTravel
                );

        graphics.fill(
                lineX,
                dividerY,
                Math.min(
                        lineX + 22,
                        margin + panelWidth - 14
                ),
                dividerY + 1,
                0xB4B6D38A
        );

        /*
         * Нижняя строка.
         */
        graphics.fill(
                margin,
                footerY,
                width - margin,
                footerY + 1,
                0x90627F48
        );

        graphics.text(
                font,
                Component.translatable(
                        "one-block-plus.ui.world_archive_hint"
                ),
                margin + 2,
                footerY + 7,
                0xFF9BAA86,
                false
        );
    }
}