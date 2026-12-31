package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockMenuPainter;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class OneBlockVanillaScreenStyleMixin {

    @Inject(
            method = "extractRenderState",
            at = @At("TAIL")
    )
    private void oneblockplus$drawOneBlockPageHeader(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        Screen screen =
                (Screen) (Object) this;

        /*
         * Сетевая игра получает собственную шапку
         * и нижнюю панель.
         */
        if (screen instanceof JoinMultiplayerScreen) {
            return;
        }

        if (!OneBlockMenuPainter.shouldStyleVanillaPage(screen)) {
            return;
        }

        OneBlockMenuPainter.drawPageChrome(
                screen,
                graphics
        );
    }
}