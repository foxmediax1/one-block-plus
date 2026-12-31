package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockCreateWorldRenderer;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreateWorldScreen.class)
public abstract class OneBlockCreateWorldStyleMixin {

    @Inject(
            method = "extractMenuBackground",
            at = @At("TAIL")
    )
    private void oneblockplus$renderCreateWorldPanels(
            GuiGraphicsExtractor graphics,
            CallbackInfo ci
    ) {

        OneBlockCreateWorldRenderer.renderMenuBackground(
                (CreateWorldScreen) (Object) this,
                graphics
        );
    }
}