package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockMenuPainter;
import net.foxmediax.oneblockplus.client.OneBlockOptionButtonRenderer;
import net.foxmediax.oneblockplus.client.OneBlockSliderRenderer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractWidget.class)
public abstract class OneBlockMenuWidgetMixin {

    @Inject(
            method = "extractRenderState",
            at = @At("TAIL")
    )
    private void oneblockplus$drawOneBlockWidgetFrame(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        AbstractWidget widget =
                (AbstractWidget) (Object) this;

        /*
         * Новые слайдеры имеют собственную рамку.
         */
        if (widget instanceof AbstractSliderButton slider
                && OneBlockSliderRenderer.shouldReplaceVanillaRendering(slider)) {
            return;
        }

        /*
         * Новые переключатели имеют собственную рамку.
         */
        if (widget instanceof AbstractButton button
                && OneBlockOptionButtonRenderer.shouldReplaceVanillaRendering(button)) {
            return;
        }

        /*
         * Остальные виджеты сохраняют прежнее оформление.
         */
        OneBlockMenuPainter.renderWidgetFrame(
                widget,
                graphics
        );
    }
}