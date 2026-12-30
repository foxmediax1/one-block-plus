package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicBedrockClusterManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(CinematicBedrockClusterManager.class)
public abstract class CinematicBedrockTimingMixin {

    @ModifyConstant(
            method = "updateFalling",
            constant = @Constant(intValue = 100)
    )
    private static int oneblockplus$shortenBedrockFall(
            int original
    ) {

        return 55;
    }
}