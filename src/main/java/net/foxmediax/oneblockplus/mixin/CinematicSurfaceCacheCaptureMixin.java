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

        /*
         * Область подготовленных чанков деревни.
         */
        CinematicWorldSurfaceCache.captureRange(
                level,
                -112,
                79,
                -96,
                95
        );
    }
}