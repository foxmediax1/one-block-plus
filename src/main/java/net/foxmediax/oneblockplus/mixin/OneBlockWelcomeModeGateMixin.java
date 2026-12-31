package net.foxmediax.oneblockplus.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

import net.foxmediax.oneblockplus.core.OneBlockMapResetManager;
import net.foxmediax.oneblockplus.core.WelcomeManager;

import org.spongepowered.asm.mixin.Mixin;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WelcomeManager.class)
public abstract class OneBlockWelcomeModeGateMixin {

    @Inject(
            method = "freezeAtSpawn(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/server/level/ServerLevel;)V",
            at = @At("HEAD")
    )
    private static void oneblockplus$pauseGameBeforeWelcome(
            ServerPlayer player,
            ServerLevel level,
            CallbackInfo ci
    ) {

        OneBlockMapResetManager.pauseForIntro(
                player
        );
    }
}