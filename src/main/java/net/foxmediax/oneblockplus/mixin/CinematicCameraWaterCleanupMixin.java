package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.CinematicCameraController;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;
import net.foxmediax.oneblockplus.core.CinematicFinalWaterCleanupManager;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.gen.Invoker;

import java.util.UUID;

@Mixin(CinematicCameraController.class)
public abstract class CinematicCameraWaterCleanupMixin {

    @Inject(
            method = "startCameraSession",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oneblockplus$waitForCompleteWaterCleanup(
            MinecraftServer server,
            UUID playerId,
            GameType originalGameType,
            Vec3 initialPosition,
            Vec3 initialLookAt,
            CallbackInfo ci
    ) {

        /*
         * Callback вызывается после очистки.
         * В этом случае разрешаем исходному методу камеры
         * выполниться без повторного запуска очистки.
         */
        if (CinematicFinalWaterCleanupManager.isCameraStartBypassed()) {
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
         * Останавливаем запуск камеры.
         *
         * Экран CinematicLoadingScreen остаётся открытым,
         * пока менеджер не закончит очистку.
         */
        ci.cancel();

        CinematicFinalWaterCleanupManager.start(
                level,
                () -> oneblockplus$invokeStartCameraSession(
                        server,
                        playerId,
                        originalGameType,
                        initialPosition,
                        initialLookAt
                )
        );
    }

    /**
     * Повторно вызывает исходный метод камеры
     * после окончания очистки воды.
     */
    @Invoker("startCameraSession")
    private static void oneblockplus$invokeStartCameraSession(
            MinecraftServer server,
            UUID playerId,
            GameType originalGameType,
            Vec3 initialPosition,
            Vec3 initialLookAt
    ) {

        throw new AssertionError(
                "Cinematic camera invoker was not transformed."
        );
    }
}