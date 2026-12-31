package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockCreateWorldRenderer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.TabButton;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TabButton.class)
public abstract class OneBlockCreateWorldTabButtonMixin {

    @Inject(
            method = "extractWidgetRenderState",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oneblockplus$replaceTabRendering(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        if (!(net.minecraft.client.Minecraft.getInstance().screen
                instanceof net.minecraft.client.gui.screens.worldselection.CreateWorldScreen)) {
            return;
        }

        TabButton button =
                (TabButton) (Object) this;

        OneBlockCreateWorldRenderer.renderTabButton(
                button,
                graphics
        );

        ci.cancel();
    }
}