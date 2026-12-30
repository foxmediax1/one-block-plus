package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.NarratorDialogueRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(NarratorDialogueRenderer.class)
public abstract class CinematicNarratorPanelLayoutMixin {

    @ModifyConstant(
            method = "render",
            constant = @Constant(intValue = 560)
    )
    private static int oneblockplus$reduceMaximumWidth(int original) {
        return 530;
    }

    @ModifyConstant(
            method = "render",
            constant = @Constant(intValue = 220)
    )
    private static int oneblockplus$reduceMinimumWidth(int original) {
        return 210;
    }

    @ModifyConstant(
            method = "render",
            constant = @Constant(intValue = 18, ordinal = 0)
    )
    private static int oneblockplus$raisePanel(int original) {
        return 36;
    }

    @ModifyConstant(
            method = "render",
            constant = @Constant(intValue = 48)
    )
    private static int oneblockplus$reduceHorizontalPadding(int original) {
        return 44;
    }

    @ModifyConstant(
            method = "render",
            constant = @Constant(intValue = 25)
    )
    private static int oneblockplus$reduceHeaderHeight(int original) {
        return 23;
    }

    @ModifyConstant(
            method = "render",
            constant = @Constant(intValue = 33)
    )
    private static int oneblockplus$reduceBodyOffset(int original) {
        return 31;
    }

    @ModifyConstant(
            method = "render",
            constant = @Constant(intValue = 11)
    )
    private static int oneblockplus$reduceLineHeight(int original) {
        return 10;
    }

    @ModifyConstant(
            method = "render",
            constant = @Constant(intValue = 44)
    )
    private static int oneblockplus$reduceBaseHeight(int original) {
        return 41;
    }
}