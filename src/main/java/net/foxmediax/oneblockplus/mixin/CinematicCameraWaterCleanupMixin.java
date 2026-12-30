package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.CinematicCameraController;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;
import net.foxmediax.oneblockplus.core.CinematicWaterCleanupManager;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

@Mixin(CinematicCameraController.class)
public abstract class CinematicCameraWaterCleanupMixin {

    @Invoker("startCameraSession")
    private static void oneblockplus$invokeStartCameraSession(
            MinecraftServer server,
            UUID playerId,
            GameType originalGameType,
            Vec3 initialPosition,
            Vec3 initialLookAt
    ) {
        throw new AssertionError();
    }

    @Inject(
            method = "startCameraSession",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oneblockplus$removeWaterBeforeCamera(
            MinecraftServer server,
            UUID playerId,
            GameType originalGameType,
            Vec3 initialPosition,
            Vec3 initialLookAt,
            CallbackInfo ci
    ) {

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
         * Откладываем камеру до завершения очистки воды.
         */
        ci.cancel();

        CinematicWaterCleanupManager.start(
                level,
                () -> CinematicWaterCleanupManager.runWithCameraStartBypass(
                        () -> oneblockplus$invokeStartCameraSession(
                                server,
                                playerId,
                                originalGameType,
                                initialPosition,
                                initialLookAt
                        )
                )
        );
    }
}