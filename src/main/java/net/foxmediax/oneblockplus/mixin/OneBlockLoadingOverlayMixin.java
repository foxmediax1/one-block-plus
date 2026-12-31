package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockStartupLoadingRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import net.minecraft.server.packs.resources.ReloadInstance;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
public abstract class OneBlockLoadingOverlayMixin {

    @Shadow
    @Final
    private ReloadInstance reload;

    @Unique
    private boolean oneblockplus$overlayClassified;

    @Unique
    private boolean oneblockplus$isInitialOverlay;

    @Inject(
            method = "extractRenderState",
            at = @At("TAIL")
    )
    private void oneblockplus$renderStartupLoading(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        /*
         * Определяем самый первый экран загрузки.
         *
         * Повторные перезагрузки ресурсов не заменяем.
         */
        if (!oneblockplus$overlayClassified) {

            oneblockplus$overlayClassified = true;

            oneblockplus$isInitialOverlay =
                    OneBlockStartupLoadingRenderer.claimInitialOverlay();
        }

        if (!oneblockplus$isInitialOverlay) {
            return;
        }

        Minecraft minecraft =
                Minecraft.getInstance();

        if (minecraft == null || reload == null) {
            return;
        }

        OneBlockStartupLoadingRenderer.render(
                graphics,
                minecraft,
                reload.getActualProgress(),
                reload.isDone()
        );
    }
}