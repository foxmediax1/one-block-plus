package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockMainMenuScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(OneBlockMainMenuScreen.class)
public abstract class OneBlockMainMenuCompactMixin {

    /*
     * Уменьшаем масштабирование на низких разрешениях.
     */
    @ModifyConstant(
            method = "init",
            constant = @Constant(
                    floatValue = 270.0F,
                    ordinal = 0
            )
    )
    private float oneblockplus$reduceVerticalScale(
            float original
    ) {
        return 320.0F;
    }

    /*
     * Уменьшаем высоту панели.
     */
    @ModifyConstant(
            method = "init",
            constant = @Constant(
                    floatValue = 270.0F,
                    ordinal = 1
            )
    )
    private float oneblockplus$reducePanelHeight(
            float original
    ) {
        return 240.0F;
    }

    @ModifyConstant(
            method = "init",
            constant = @Constant(floatValue = 292.0F)
    )
    private float oneblockplus$reduceButtonWidth(
            float original
    ) {
        return 252.0F;
    }

    @ModifyConstant(
            method = "init",
            constant = @Constant(floatValue = 38.0F)
    )
    private float oneblockplus$reduceButtonHeight(
            float original
    ) {
        return 34.0F;
    }

    @ModifyConstant(
            method = "init",
            constant = @Constant(floatValue = 20.0F)
    )
    private float oneblockplus$reduceSidePadding(
            float original
    ) {
        return 16.0F;
    }

    @ModifyConstant(
            method = "init",
            constant = @Constant(floatValue = 9.0F)
    )
    private float oneblockplus$reduceButtonGap(
            float original
    ) {
        return 7.0F;
    }

    @ModifyConstant(
            method = "init",
            constant = @Constant(floatValue = 57.0F)
    )
    private float oneblockplus$raiseButtons(
            float original
    ) {
        return 50.0F;
    }

    /*
     * Уменьшаем декоративные блоки в главном меню.
     */
    @ModifyConstant(
            method = "drawHero",
            constant = @Constant(intValue = 8)
    )
    private int oneblockplus$reduceLogoUnit(
            int original
    ) {
        return 6;
    }

    @ModifyConstant(
            method = "drawHero",
            constant = @Constant(intValue = 76)
    )
    private int oneblockplus$reduceLargeBlock(
            int original
    ) {
        return 60;
    }

    @ModifyConstant(
            method = "drawHero",
            constant = @Constant(intValue = 51)
    )
    private int oneblockplus$reduceMediumBlock(
            int original
    ) {
        return 42;
    }

    @ModifyConstant(
            method = "drawHero",
            constant = @Constant(intValue = 35)
    )
    private int oneblockplus$reduceSmallBlock(
            int original
    ) {
        return 29;
    }

    @ModifyConstant(
            method = "drawHero",
            constant = @Constant(intValue = 30)
    )
    private int oneblockplus$reducePickaxeIcon(
            int original
    ) {
        return 24;
    }

    @ModifyConstant(
            method = "drawHero",
            constant = @Constant(intValue = 24)
    )
    private int oneblockplus$reduceEmeraldIcon(
            int original
    ) {
        return 20;
    }

    @ModifyConstant(
            method = "drawHero",
            constant = @Constant(intValue = 22)
    )
    private int oneblockplus$reduceBeehiveIcon(
            int original
    ) {
        return 18;
    }
}