package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.CinematicCameraController;
import net.foxmediax.oneblockplus.core.CinematicCameraChunkFollowManager;

import org.spongepowered.asm.mixin.Mixin;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicCameraController.class)
public abstract class CinematicCameraChunkFollowMixin {

    /*
     * Подключаем дополнительный серверный обработчик
     * сразу после регистрации основного обработчика камеры.
     *
     * Благодаря порядку регистрации сначала обновляется
     * позиция камеры, а затем за ней перемещается игрок.
     */

    @Inject(
            method = "registerServerTick",
            at = @At("TAIL")
    )
    private static void oneblockplus$registerCameraChunkFollow(
            CallbackInfo ci
    ) {

        CinematicCameraChunkFollowManager.register();
    }
}