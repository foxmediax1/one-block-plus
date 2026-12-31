package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockWorldSelectionScreen;

import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.layouts.FrameLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeaderAndFooterLayout.class)
public abstract class OneBlockWorldSelectionTitleMixin {

    @Shadow
    @Final
    private Screen screen;

    @Shadow
    @Final
    private FrameLayout headerFrame;

    /*
     * После каждого перерасчёта расположения
     * перемещаем стандартный заголовок за экран.
     */
    @Inject(
            method = "arrangeElements()V",
            at = @At("TAIL")
    )
    private void oneblockplus$moveWorldTitleOutside(
            CallbackInfo ci
    ) {

        /*
         * Остальные экраны не затрагиваем.
         */
        if (!(screen instanceof OneBlockWorldSelectionScreen)) {
            return;
        }

        /*
         * Ищем текстовый виджет стандартного заголовка.
         * Поле поиска имеет большую высоту, поэтому
         * под это условие не попадает.
         */
        headerFrame.visitChildren(element -> {

            if (element instanceof StringWidget
                    && element.getHeight() <= 14) {

                element.setPosition(
                        screen.width + 256,
                        element.getY()
                );
            }
        });
    }
}