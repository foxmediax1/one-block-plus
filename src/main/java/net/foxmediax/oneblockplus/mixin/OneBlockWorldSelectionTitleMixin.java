package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.OneBlockWorldSelectionScreen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.layouts.HeaderAndFooterLayout;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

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

    @Inject(
            method = "addTitleHeader(Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/Font;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void oneblockplus$removeVanillaWorldTitle(
            Component component,
            Font font,
            CallbackInfo ci
    ) {

        if (screen instanceof OneBlockWorldSelectionScreen) {
            ci.cancel();
        }
    }
}