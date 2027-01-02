package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockDeleteWorldDialogRenderer;
import net.foxmediax.oneblockplus.client.OneBlockMenuPainter;
import net.foxmediax.oneblockplus.client.OneBlockMenuTheme;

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
            method = "extractBackground",
            at = @At("TAIL")
    )
    private void oneblockplus$drawDeleteWorldDialog(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        OneBlockDeleteWorldDialogRenderer.renderBackground(
                (Screen) (Object) this,
                graphics
        );
    }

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
         * Настройки используют отдельную компоновку.
         *
         * Не рисуем:
         * - ONE BLOCK+ SETTINGS;
         * - верхнюю декоративную панель;
         * - нижнюю анимированную линию;
         * - старую нижнюю подпись.
         */
        if (OneBlockMenuTheme.isSettingsScreen(screen)) {
            return;
        }

        /*
         * Сетевая игра использует собственное оформление.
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
