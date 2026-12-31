package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockMenuBackground;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class OneBlockMenuBackgroundMixin {

    @Inject(
            method = "extractBackground",
            at = @At("TAIL")
    )
    private void oneblockplus$renderBiomeBackground(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        Screen screen =
                (Screen) (Object) this;

        if (!OneBlockMenuBackground.shouldRenderVanillaBackground(screen)) {
            return;
        }

        OneBlockMenuBackground.render(
                screen,
                graphics,
                OneBlockMenuBackground.sceneFor(screen)
        );
    }
}