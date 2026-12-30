package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.CinematicNarrationHud;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(CinematicNarrationHud.class)
public abstract class CinematicNarrationDelayMixin {

    @ModifyConstant(
            method = "<clinit>",
            constant = @Constant(intValue = 3500)
    )
    private static int oneblockplus$delayBedrockDialogue(
            int original
    ) {

        return 3600;
    }
}