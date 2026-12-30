package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.CinematicCameraController;
import net.foxmediax.oneblockplus.client.CinematicLoadingScreen;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import net.minecraft.client.Minecraft;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicCameraController.class)
public abstract class CinematicLoadingScreenMixin {

    /*
     * ==============================================
     * ПРОДОЛЖЕНИЕ ЗАГРУЗКИ ПОСЛЕ ТЕЛЕПОРТАЦИИ
     * ==============================================
     */

    @Inject(
            method = "playDemo",
            at = @At("HEAD")
    )
    private static void oneblockplus$continueLoadingAfterTeleport(
            Minecraft client,
            CallbackInfo ci
    ) {

        if (client.player == null
                || client.level == null) {
            return;
        }

        if (!client.level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        CinematicLoadingScreen.showCinematicPreparation(
                client
        );
    }

    /*
     * ==============================================
     * ЗАКРЫТИЕ ПРИ ОШИБКЕ ЗАПУСКА
     * ==============================================
     */

    @Inject(
            method = "cancelLaunch",
            at = @At("TAIL")
    )
    private static void oneblockplus$closeLoadingAfterFailure(
            CallbackInfo ci
    ) {

        Minecraft.getInstance().execute(() -> {

            Minecraft client =
                    Minecraft.getInstance();

            if (client.screen instanceof CinematicLoadingScreen) {

                client.setScreen(null);
            }
        });
    }
}