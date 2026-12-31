package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockMenuPainter;
import net.foxmediax.oneblockplus.client.OneBlockUiAnimations;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ProgressScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Locale;

@Mixin(ProgressScreen.class)
public abstract class OneBlockSaveProgressMixin {

    @Shadow
    private Component header;

    @Shadow
    private Component stage;

    @Shadow
    private int progress;

    @Inject(
            method = "extractRenderState",
            at = @At("TAIL")
    )
    private void oneblockplus$renderSavingAnimation(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        if (header == null) {
            return;
        }

        String headerText =
                header.getString().toLowerCase(Locale.ROOT);

        /*
         * Не трогаем другие ProgressScreen,
         * если они используются игрой.
         */
        if (!headerText.contains("saving")
                && !headerText.contains("сохран")) {
            return;
        }

        Minecraft client =
                Minecraft.getInstance();

        Screen screen =
                (Screen) (Object) this;

        int width =
                screen.width;

        int height =
                screen.height;

        if (width <= 0 || height <= 0) {
            return;
        }

        long now =
                System.nanoTime();

        float pulse =
                (float) (
                        0.5D
                                + 0.5D * Math.sin(now / 450_000_000.0D)
                );

        int panelWidth =
                Math.min(
                        520,
                        width - 32
                );

        int panelHeight =
                166;

        int panelX =
                (width - panelWidth) / 2;

        int panelY =
                (height - panelHeight) / 2;

        /*
         * Затемняем стандартный экран сохранения,
         * затем выводим собственную панель.
         */
        graphics.fill(
                0,
                0,
                width,
                height,
                0xD90A140D
        );

        graphics.fill(
                panelX,
                panelY,
                panelX + panelWidth,
                panelY + panelHeight,
                0xF00B170F
        );

        int border =
                OneBlockUiAnimations.blend(
                        0xFF526C3B,
                        0xFFA8C77B,
                        pulse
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
                panelY + 24,
                7
        );

        graphics.text(
                client.font,
                header,
                panelX + 54,
                panelY + 24,
                0xFFE7EEDB,
                true
        );

        Component stageText =
                stage != null
                        ? stage
                        : Component.literal(
                        "Записываем изменения и данные мира..."
                );

        graphics.text(
                client.font,
                stageText,
                panelX + 24,
                panelY + 66,
                0xFF9EAD8B,
                false
        );

        int barX =
                panelX + 24;

        int barY =
                panelY + 105;

        int barWidth =
                panelWidth - 48;

        int barHeight =
                7;

        graphics.fill(
                barX,
                barY,
                barX + barWidth,
                barY + barHeight,
                0xFF263427
        );

        int percentage =
                Math.max(
                        0,
                        Math.min(100, progress)
                );

        if (percentage > 0) {

            int filledWidth =
                    Math.round(
                            barWidth * percentage / 100.0F
                    );

            graphics.fill(
                    barX,
                    barY,
                    barX + filledWidth,
                    barY + barHeight,
                    0xFF91B568
            );

        } else {

            /*
             * Когда игра не сообщает процент,
             * используем движущийся индикатор.
             */
            int segmentWidth =
                    Math.max(36, barWidth / 4);

            int travel =
                    Math.max(1, barWidth - segmentWidth);

            int offset =
                    Math.floorMod(
                            (int) (now / 8_000_000L),
                            travel
                    );

            graphics.fill(
                    barX + offset,
                    barY,
                    barX + offset + segmentWidth,
                    barY + barHeight,
                    border
            );
        }

        String percentText =
                percentage > 0
                        ? percentage + "%"
                        : "…";

        graphics.text(
                client.font,
                Component.literal(percentText),
                panelX + panelWidth - 24
                        - client.font.width(percentText),
                panelY + 125,
                0xFFB7C99D,
                false
        );

        graphics.fill(
                panelX + 24,
                panelY + 146,
                panelX + panelWidth - 24,
                panelY + 147,
                0x775E7945
        );

        graphics.text(
                client.font,
                Component.literal("Пожалуйста, не закрывайте игру"),
                panelX + 24,
                panelY + 151,
                0xFF788B6B,
                false
        );
    }
}