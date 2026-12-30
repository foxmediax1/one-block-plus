package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicBeaconLightningManager;
import net.foxmediax.oneblockplus.core.CinematicSurfaceBeaconManager;

import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicSurfaceBeaconManager.class)
public abstract class CinematicBeaconLightningMixin {

    @Inject(
            method = "transform",
            at = @At("TAIL")
    )
    private static void oneblockplus$startBeaconLightning(
            ServerLevel level,
            CallbackInfo ci
    ) {

        CinematicBeaconLightningManager.start(level);
    }

    @Inject(
            method = "clear",
            at = @At("TAIL")
    )
    private static void oneblockplus$stopBeaconLightning(
            ServerLevel level,
            CallbackInfo ci
    ) {

        CinematicBeaconLightningManager.stop(level);
    }
}