package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.world.OneBlockWorldInstaller;

import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.IOException;

@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldScreenMixin {

    @Inject(
            method = "createLevel",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oneblockplus$prepareNewWorld(
            CallbackInfo ci
    ) {

        CreateWorldScreen screen =
                (CreateWorldScreen) (Object) this;

        WorldCreationUiState uiState =
                screen.getUiState();

        try {

            // Копируем оригинальную карту в новое сохранение.
            OneBlockWorldInstaller.prepareNewWorld(
                    uiState.getTargetFolder()
            );

            // Активируем оригинальный datapack.
            OneBlockWorldInstaller.enableOriginalDataPack(
                    uiState
            );

            OneBlockPlus.LOGGER.info(
                    "One Block+ world creation prepared: {}",
                    uiState.getTargetFolder()
            );

        } catch (IOException | RuntimeException exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to prepare One Block+ world. "
                            + "World creation has been cancelled.",
                    exception
            );

            // Не создаём пустой мир без оригинальной карты.
            ci.cancel();
        }
    }
}