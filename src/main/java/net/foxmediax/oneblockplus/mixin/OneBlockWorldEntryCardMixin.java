package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockUiAnimations;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.worldselection.WorldSelectionList;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WorldSelectionList.WorldListEntry.class)
public abstract class OneBlockWorldEntryCardMixin {

    @Inject(
            method = "extractContent(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIZF)V",
            at = @At("HEAD")
    )
    private void oneblockplus$drawWorldCard(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            boolean hovered,
            float partialTick,
            CallbackInfo ci
    ) {

        WorldSelectionList.WorldListEntry entry =
                (WorldSelectionList.WorldListEntry) (Object) this;

        int x =
                entry.getX();

        int y =
                entry.getY();

        int width =
                entry.getWidth();

        int height =
                entry.getHeight();

        if (width < 60 || height < 28) {
            return;
        }

        long now =
                OneBlockUiAnimations.nowMillis();

        float pulse =
                hovered
                        ? (float) (
                        0.5D
                                + 0.5D * Math.sin(now / 170.0D)
                )
                        : 0.0F;

        int border =
                hovered
                        ? OneBlockUiAnimations.blend(
                        0xFF789557,
                        0xFFD5EBA9,
                        pulse
                )
                        : 0xB45B7544;

        int background =
                hovered
                        ? 0xE51A2A1C
                        : 0xC70A170F;

        /*
         * Фон карточки.
         */
        graphics.fill(
                x + 2,
                y + 2,
                x + width - 2,
                y + height - 2,
                background
        );

        graphics.outline(
                x + 1,
                y + 1,
                width - 2,
                height - 2,
                border
        );

        /*
         * Левая цветовая полоса.
         */
        graphics.fill(
                x + 2,
                y + 3,
                x + 5,
                y + height - 3,
                hovered
                        ? 0xFFB6D58B
                        : 0xFF6D8B4F
        );

        /*
         * Нижний движущийся блик.
         */
        int travel =
                Math.max(1, width - 16);

        int sweepX =
                x + 8
                        + Math.floorMod(
                        (int) (now / 10L),
                        travel
                );

        graphics.fill(
                x + 8,
                y + height - 3,
                x + width - 8,
                y + height - 2,
                0x705E7945
        );

        if (hovered) {

            graphics.fill(
                    sweepX,
                    y + height - 3,
                    Math.min(
                            sweepX + 18,
                            x + width - 8
                    ),
                    y + height - 2,
                    0xFFD1E9A1
            );
        }
    }
}