package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockMenuPainter;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CreateWorldScreen.class)
public abstract class OneBlockCreateWorldStyleMixin {

    @Inject(
            method = "extractRenderState",
            at = @At("TAIL")
    )
    private void oneblockplus$drawCreateWorldBranding(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        OneBlockMenuPainter.drawCreateWorldChrome(
                (CreateWorldScreen) (Object) this,
                graphics
        );
    }
}