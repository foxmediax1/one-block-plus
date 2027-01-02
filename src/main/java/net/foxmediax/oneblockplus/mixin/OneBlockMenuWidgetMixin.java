package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockDeleteWorldDialogRenderer;
import net.foxmediax.oneblockplus.client.OneBlockMenuPainter;
import net.foxmediax.oneblockplus.client.OneBlockOptionButtonRenderer;
import net.foxmediax.oneblockplus.client.OneBlockSliderRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;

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

        Screen screen =
                Minecraft.getInstance().screen;

        /*
         * Для удаления мира используется отдельная рамка:
         * красная для подтверждения и зелёная для отмены.
         */
        if (OneBlockDeleteWorldDialogRenderer.renderButtonFrame(
                widget,
                screen,
                graphics
        )) {
            return;
        }

        /*
         * Вкладки создания мира имеют отдельный рендерер.
         */
        if (widget instanceof TabButton
                && screen instanceof CreateWorldScreen) {
            return;
        }

        /*
         * Слайдеры имеют собственную отрисовку.
         */
        if (widget instanceof AbstractSliderButton slider
                && OneBlockSliderRenderer.shouldReplaceVanillaRendering(slider)) {
            return;
        }

        /*
         * Кнопки настроек и создания мира
         * имеют собственную отрисовку.
         */
        if (widget instanceof AbstractButton button
                && OneBlockOptionButtonRenderer.shouldReplaceVanillaRendering(button)) {
            return;
        }

        OneBlockMenuPainter.renderWidgetFrame(
                widget,
                graphics
        );
    }
}
