package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicBedrockSkyEffectsManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Отключает старые повторяющиеся удары молний высоко над деревней.
 */
@Mixin(CinematicBedrockSkyEffectsManager.class)
public abstract class CinematicBedrockSkyLightningSuppressMixin {

    @Inject(
            method = "spawnSkyLightning",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oneblockplus$disableOldSkyLightning(
            CallbackInfo ci
    ) {

        ci.cancel();
    }
}