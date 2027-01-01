package net.foxmediax.oneblockplus.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.foxmediax.oneblockplus.core.CinematicBedrockSequenceManager;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;
import net.foxmediax.oneblockplus.core.CinematicBedrockClusterManager;

import org.spongepowered.asm.mixin.Mixin;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicBedrockClusterManager.class)
public abstract class CinematicBedrockClusterHoldMixin {

    @Inject(
            method = "tick(Lnet/minecraft/server/MinecraftServer;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oneblockplus$holdClusterDuringOrbit(
            MinecraftServer server,
            CallbackInfo ci
    ) {

        ServerLevel level =
                server.getLevel(
                        CinematicDimensionManager.DIMENSION_KEY
                );

        if (level == null) {
            return;
        }

        if (CinematicBedrockSequenceManager
                .isHoldingCluster(level)) {

            /*
             * Не обновляем возраст и положение сферы.
             * Она остаётся в небе до схождения эндерменов.
             */
            ci.cancel();
        }
    }
}