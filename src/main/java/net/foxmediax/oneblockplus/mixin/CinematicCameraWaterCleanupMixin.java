package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.CinematicCameraController;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;
import net.foxmediax.oneblockplus.core.CinematicWaterCleanupManager;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicCameraController.class)
public abstract class CinematicCameraWaterCleanupMixin {

    @Inject(
            method = "startCameraSession",
            at = @At("HEAD")
    )
    private static void oneblockplus$startBackgroundWaterCleanup(
            net.minecraft.server.MinecraftServer server,
            java.util.UUID playerId,
            net.minecraft.world.level.GameType originalGameType,
            net.minecraft.world.phys.Vec3 initialPosition,
            net.minecraft.world.phys.Vec3 initialLookAt,
            CallbackInfo ci
    ) {

        /*
         * Если камера запускается из внутреннего callback,
         * повторно очистку не регистрируем.
         */
        if (CinematicWaterCleanupManager.isCameraStartBypassed()) {
            return;
        }

        ServerPlayer player =
                server.getPlayerList().getPlayer(playerId);

        if (player == null) {
            return;
        }

        ServerLevel level =
                (ServerLevel) player.level();

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        /*
         * Запускаем очистку в фоне.
         * Не отменяем startCameraSession:
         * камера должна стартовать сразу после подготовки деревни.
         */
        CinematicWaterCleanupManager.start(
                level,
                null
        );
    }
}