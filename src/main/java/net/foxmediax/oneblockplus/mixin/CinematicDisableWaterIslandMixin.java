package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.core.CinematicWorldBuildManager;

import net.minecraft.server.level.ServerLevel;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CinematicWorldBuildManager.class)
public abstract class CinematicDisableWaterIslandMixin {

    @Inject(
            method = "isWaterAroundSettlement",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oneblockplus$disableIslandMode(
            ServerLevel level,
            CallbackInfoReturnable<Boolean> cir
    ) {

        /*
         * Генератор больше не создаёт острова
         * и береговые колонки с водой.
         */
        cir.setReturnValue(false);
    }
}