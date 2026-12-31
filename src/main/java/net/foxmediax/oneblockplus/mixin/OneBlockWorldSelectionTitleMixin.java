package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockWorldSelectionScreen;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class OneBlockWorldSelectionTitleMixin {

    @Shadow
    @Final
    @Mutable
    protected Component title;

    @Inject(
            method = "extractRenderState",
            at = @At("HEAD")
    )
    private void oneblockplus$hideWorldSelectionTitle(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float partialTick,
            CallbackInfo ci
    ) {

        if ((Object) this instanceof OneBlockWorldSelectionScreen) {
            this.title = Component.empty();
        }
    }
}