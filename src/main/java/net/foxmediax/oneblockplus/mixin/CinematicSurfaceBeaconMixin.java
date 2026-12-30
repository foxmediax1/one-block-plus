package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicBedrockBeaconManager;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;
import net.foxmediax.oneblockplus.core.CinematicSurfaceBeaconManager;

import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicBedrockBeaconManager.class)
public abstract class CinematicSurfaceBeaconMixin {

    @Inject(
            method = "transform",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oneblockplus$createSurfaceBeacon(
            ServerLevel level,
            CallbackInfo ci
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        ci.cancel();

        CinematicSurfaceBeaconManager.transform(level);
    }

    @Inject(
            method = "clear",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oneblockplus$clearSurfaceBeacon(
            ServerLevel level,
            CallbackInfo ci
    ) {

        ci.cancel();

        CinematicSurfaceBeaconManager.clear(level);
    }
}