package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockOptionButtonRenderer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
public abstract class OneBlockOptionButtonRenderMixin {

    @Inject(
            method = "extractWidgetRenderState",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oneblockplus$replaceVanillaButtonRendering(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        AbstractButton button =
                (AbstractButton) (Object) this;

        if (!OneBlockOptionButtonRenderer.shouldReplaceVanillaRendering(button)) {
            return;
        }

        OneBlockOptionButtonRenderer.render(
                button,
                graphics
        );

        /*
         * Не позволяем Minecraft рисовать
         * стандартную серую поверхность и спрайты.
         *
         * Обработчики нажатий не затрагиваются.
         */
        ci.cancel();
    }
}