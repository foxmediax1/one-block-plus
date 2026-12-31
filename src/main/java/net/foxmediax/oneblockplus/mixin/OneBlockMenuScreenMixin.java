package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockMenuTheme;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class OneBlockMenuScreenMixin {

    @Inject(
            method = "extractRenderState",
            at = @At("TAIL")
    )
    private void oneblockplus$renderMenuBranding(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        OneBlockMenuTheme.renderHeader(
                (Screen) (Object) this,
                graphics
        );
    }
}