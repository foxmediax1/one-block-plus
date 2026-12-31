package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SelectWorldScreen.class)
public abstract class OneBlockWorldSelectionTitleMixin {

    @Shadow
    @Final
    @Mutable
    protected Component title;

    @Inject(
            method = "init()V",
            at = @At("TAIL")
    )
    private void oneblockplus$hideWorldSelectionTitle(
            CallbackInfo ci
    ) {
        this.title = Component.empty();
    }
}