package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicApocalypseWorldManager;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;
import net.foxmediax.oneblockplus.core.CinematicWorldSurfaceCache;

import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicApocalypseWorldManager.class)
public abstract class CinematicSurfaceCacheCaptureMixin {

    private static final int CENTER_X = -18;
    private static final int CENTER_Z = 0;

    private static final int RADIUS = 3000;

    @Inject(
            method = "start",
            at = @At("TAIL")
    )
    private static void oneblockplus$captureOriginalSurface(
            ServerLevel level,
            CallbackInfo ci
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        CinematicWorldSurfaceCache.captureRange(
                level,
                CENTER_X - RADIUS,
                CENTER_X + RADIUS,
                CENTER_Z - RADIUS,
                CENTER_Z + RADIUS
        );
    }
}