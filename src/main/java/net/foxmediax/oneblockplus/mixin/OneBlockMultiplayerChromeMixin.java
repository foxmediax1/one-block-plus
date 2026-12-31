package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockMenuPainter;
import net.foxmediax.oneblockplus.client.OneBlockMultiplayerLayout;
import net.foxmediax.oneblockplus.client.OneBlockUiAnimations;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class OneBlockMultiplayerChromeMixin {

    private static final int HEADER_Y = 14;
    private static final int HEADER_HEIGHT = 56;
    private static final int PANEL_Y = 78;
    private static final int MARGIN = 18;

    @Inject(
            method = "extractBackground",
            at = @At("TAIL")
    )
    private void oneblockplus$renderMultiplayerInterface(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        Screen screen =
                (Screen) (Object) this;

        if (!(screen instanceof JoinMultiplayerScreen)) {
            return;
        }

        Minecraft minecraft =
                Minecraft.getInstance();

        int width =
                minecraft.getWindow().getGuiScaledWidth();

        int height =
                minecraft.getWindow().getGuiScaledHeight();

        int panelWidth =
                width - MARGIN * 2;

        /*
         * Лёгкое затемнение фоновой сцены.
         */
        graphics.fill(
                0,
                0,
                width,
                height,
                0x30061009
        );

        /*
         * ==========================================
         * ВЕРХНЯЯ ПАНЕЛЬ
         * ==========================================
         */

        graphics.fill(
                MARGIN,
                HEADER_Y,
                width - MARGIN,
                HEADER_Y + HEADER_HEIGHT,
                0xE50A160F
        );

        graphics.outline(
                MARGIN,
                HEADER_Y,
                panelWidth,
                HEADER_HEIGHT,
                0xFF627F48
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                MARGIN,
                HEADER_Y,
                panelWidth,
                HEADER_HEIGHT
        );

        /*
         * Блок земли с травой.
         */
        int logoX =
                MARGIN + 16;

        int logoY =
                HEADER_Y + 14;

        int logoSize =
                28;

        OneBlockMenuPainter.drawVoxelBlock(
                graphics,
                logoX,
                logoY,
                logoSize
        );

        int textX =
                logoX + logoSize + 12;

        graphics.text(
                minecraft.font,
                Component.literal("СЕТЕВАЯ ИГРА"),
                textX,
                HEADER_Y + 13,
                0xFFE8EFD9,
                true
        );

        graphics.text(
                minecraft.font,
                Component.literal("Подключение к серверам"),
                textX,
                HEADER_Y + 29,
                0xFFA4B98A,
                false
        );

        String edition =
                "MULTIPLAYER";

        graphics.text(
                minecraft.font,
                Component.literal(edition),
                width - MARGIN - 18 - minecraft.font.width(edition),
                HEADER_Y + 23,
                0xFF829B68,
                true
        );

        /*
         * ==========================================
         * ЦЕНТРАЛЬНАЯ ПАНЕЛЬ СЕРВЕРОВ
         * ==========================================
         */

        int[] footer =
                OneBlockMultiplayerLayout.getFooterBounds(
                        screen,
                        width,
                        height
                );

        int panelBottom =
                Math.max(
                        PANEL_Y + 82,
                        footer[1] - 10
                );

        int panelHeight =
                panelBottom - PANEL_Y;

        graphics.fill(
                MARGIN,
                PANEL_Y,
                width - MARGIN,
                panelBottom,
                0xB907120B
        );

        graphics.outline(
                MARGIN,
                PANEL_Y,
                panelWidth,
                panelHeight,
                0x925E7945
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                MARGIN,
                PANEL_Y,
                panelWidth,
                panelHeight
        );

        graphics.text(
                minecraft.font,
                Component.literal("ДОСТУПНЫЕ СЕРВЕРЫ"),
                MARGIN + 16,
                PANEL_Y + 7,
                0xFFB9CC9D,
                true
        );

        /*
         * Разделитель под заголовком.
         */
        int dividerY =
                PANEL_Y + 23;

        graphics.fill(
                MARGIN + 14,
                dividerY,
                width - MARGIN - 14,
                dividerY + 1,
                0x805B7544
        );

        /*
         * Анимированный световой акцент.
         */
        long now =
                OneBlockUiAnimations.nowMillis();

        int lineTravel =
                Math.max(
                        1,
                        panelWidth - 28
                );

        int lineX =
                MARGIN + 14
                        + Math.floorMod(
                        (int) (now / 12L),
                        lineTravel
                );

        graphics.fill(
                lineX,
                dividerY,
                Math.min(
                        lineX + 22,
                        width - MARGIN - 14
                ),
                dividerY + 1,
                0xB4B6D38A
        );

        /*
         * ==========================================
         * НИЖНЯЯ ПАНЕЛЬ КНОПОК
         * ==========================================
         */

        int footerLeft =
                footer[0];

        int footerTop =
                footer[1];

        int footerRight =
                footer[2];

        int footerBottom =
                footer[3];

        int footerWidth =
                Math.max(
                        1,
                        footerRight - footerLeft
                );

        int footerHeight =
                Math.max(
                        1,
                        footerBottom - footerTop
                );

        graphics.fill(
                footerLeft,
                footerTop,
                footerRight,
                footerBottom,
                0xE50A160F
        );

        graphics.outline(
                footerLeft,
                footerTop,
                footerWidth,
                footerHeight,
                0xFF627F48
        );

        OneBlockMenuPainter.drawPixelCorners(
                graphics,
                footerLeft,
                footerTop,
                footerWidth,
                footerHeight
        );
    }
}