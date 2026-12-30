package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicAAAParticlesManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Отключает повторяющиеся AAA-молнии вокруг бедрокового ядра.
 * Взрывные эффекты ядра при этом сохраняются.
 */
@Mixin(CinematicAAAParticlesManager.class)
public abstract class CinematicAAALightningSuppressMixin {

    @Inject(
            method = "spawnLightning",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oneblockplus$disableRepeatedCoreLightning(
            CallbackInfo ci
    ) {

        ci.cancel();
    }
}