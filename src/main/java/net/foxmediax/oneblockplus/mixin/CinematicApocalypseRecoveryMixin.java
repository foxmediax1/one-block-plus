package net.foxmediax.oneblockplus.mixin;

import net.minecraft.server.level.ServerLevel;

import net.foxmediax.oneblockplus.core.CinematicApocalypseWorldManager;

import org.spongepowered.asm.mixin.Mixin;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicApocalypseWorldManager.class)
public abstract class CinematicApocalypseRecoveryMixin {

    @Inject(
            method = "beginDestruction(Lnet/minecraft/server/level/ServerLevel;)V",
            at = @At("HEAD")
    )
    private static void oneblockplus$ensureApocalypsePrepared(
            ServerLevel level,
            CallbackInfo ci
    ) {

        /*
         * start() ничего не меняет, если сессия уже существует.
         * Если подготовка была пропущена, она будет создана сейчас.
         */
        CinematicApocalypseWorldManager.start(level);
    }
}