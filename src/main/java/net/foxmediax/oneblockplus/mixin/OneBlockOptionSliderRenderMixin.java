package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockSliderRenderer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(
        targets = "net.minecraft.client.OptionInstance$OptionInstanceSliderButton"
)
public abstract class OneBlockOptionSliderRenderMixin {

    @Inject(
            method = "extractWidgetRenderState",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oneblockplus$replaceOptionSliderRendering(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        AbstractSliderButton slider =
                (AbstractSliderButton) (Object) this;

        if (!OneBlockSliderRenderer.shouldReplaceVanillaRendering(slider)) {
            return;
        }

        OneBlockSliderRenderer.render(
                slider,
                graphics
        );

        ci.cancel();
    }
}