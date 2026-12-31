package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockMainMenuScreen;
import net.foxmediax.oneblockplus.client.OneBlockPauseMenuScreen;
import net.foxmediax.oneblockplus.client.OneBlockSettingsScreen;
import net.foxmediax.oneblockplus.client.OneBlockStartupLoadingScreen;
import net.foxmediax.oneblockplus.client.OneBlockWorldSelectionScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class OneBlockMenuScreenRouterMixin {

    @Inject(
            method = "setScreen",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oneblockplus$redirectVanillaMenus(
            Screen requestedScreen,
            CallbackInfo ci
    ) {

        if (requestedScreen == null) {
            return;
        }

        Minecraft client =
                (Minecraft) (Object) this;

        /*
         * Главное меню.
         */
        if (requestedScreen instanceof TitleScreen) {

            ci.cancel();

            if (OneBlockStartupLoadingScreen.markFirstDisplay()) {

                client.setScreen(
                        new OneBlockStartupLoadingScreen()
                );

            } else {

                client.setScreen(
                        new OneBlockMainMenuScreen()
                );
            }

            return;
        }

        /*
         * Меню паузы.
         */
        if (requestedScreen.getClass() == PauseScreen.class
                && requestedScreen instanceof PauseScreen pause
                && pause.showsPauseMenu()) {

            ci.cancel();

            client.setScreen(
                    new OneBlockPauseMenuScreen()
            );

            return;
        }

        /*
         * Центр настроек.
         */
        if (requestedScreen.getClass() == OptionsScreen.class
                && requestedScreen instanceof OptionsScreen options) {

            Screen parent =
                    options.getLastScreen();

            ci.cancel();

            client.setScreen(
                    new OneBlockSettingsScreen(
                            parent,
                            client.level != null
                    )
            );

            return;
        }

        /*
         * Выбор мира.
         * Сохраняем исходный экран возврата.
         */
        if (requestedScreen.getClass() == SelectWorldScreen.class) {

            Screen parent =
                    ((SelectWorldScreenAccessor) requestedScreen)
                            .oneblockplus$getLastScreen();

            ci.cancel();

            client.setScreen(
                    new OneBlockWorldSelectionScreen(parent)
            );
        }
    }
}