package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Minecraft;

import net.foxmediax.oneblockplus.client.DeferredDimensionScreenManager;
import net.foxmediax.oneblockplus.client.DimensionLoadingScreen;

import org.spongepowered.asm.mixin.Mixin;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(DimensionLoadingScreen.class)
public abstract class DimensionLoadingScreenQueueMixin {

    @Inject(
            method = "closeLoadingScreen(Lnet/minecraft/client/Minecraft;Ljava/lang/String;)V",
            at = @At("TAIL")
    )
    private void oneblockplus$openDeferredScreen(
            Minecraft client,
            String reason,
            CallbackInfo ci
    ) {

        DeferredDimensionScreenManager.openPending(
                client
        );
    }
}