package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicDimensionManager;
import net.foxmediax.oneblockplus.core.CinematicInstantWorldShatterManager;
import net.foxmediax.oneblockplus.core.CinematicFastWorldShatterManager;

import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicFastWorldShatterManager.class)
public abstract class CinematicInstantWorldShatterMixin {

    @Inject(
            method = "start",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oneblockplus$destroyWorldInstantly(
            ServerLevel level,
            CallbackInfo ci
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        ci.cancel();

        CinematicInstantWorldShatterManager.destroy(level);
    }
}