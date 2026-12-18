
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
            method = "onCreate",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oneblockplus$prepareWorld(CallbackInfo ci) {

        CreateWorldScreen screen =
                (CreateWorldScreen) (Object) this;

        WorldCreationUiState uiState = screen.getUiState();

        String worldFolderName = uiState.getTargetFolder();

        try {

            OneBlockWorldInstaller.prepareNewWorld(
                    worldFolderName
            );

        } catch (IOException | RuntimeException exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to prepare the original OneBlock world.",
                    exception
            );

            ci.cancel();
        }
    }
}
