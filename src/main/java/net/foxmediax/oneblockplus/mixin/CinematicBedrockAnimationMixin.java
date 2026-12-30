package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicBedrockClusterManager;
import net.foxmediax.oneblockplus.core.CinematicBedrockExtraAnimationManager;

import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicBedrockClusterManager.class)
public abstract class CinematicBedrockAnimationMixin {

    @Inject(
            method = "start",
            at = @At("TAIL")
    )
    private static void oneblockplus$startExtraAnimations(
            ServerLevel level,
            CallbackInfo ci
    ) {

        CinematicBedrockExtraAnimationManager.start(level);
    }

    @Inject(
            method = "stop",
            at = @At("HEAD")
    )
    private static void oneblockplus$stopExtraAnimations(
            ServerLevel level,
            CallbackInfo ci
    ) {

        CinematicBedrockExtraAnimationManager.stop(level);
    }
}