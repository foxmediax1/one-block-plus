package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Minecraft;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.foxmediax.oneblockplus.client.CinematicNarrationHud;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;

import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicNarrationHud.class)
public abstract class CinematicNarrationDimensionBindMixin {

    @Shadow
    private static ResourceKey<Level> sceneDimensionKey;

    @Inject(
            method = "tick(Z)V",
            at = @At("HEAD")
    )
    private static void oneblockplus$bindActualCinematicDimension(
            boolean cinematicActive,
            CallbackInfo ci
    ) {

        if (!cinematicActive) {
            return;
        }

        Minecraft client =
                Minecraft.getInstance();

        if (client.level == null) {
            return;
        }

        /*
         * Не связываем сценарий с Верхним миром,
         * если игрок ещё не завершил переход.
         */
        if (!client.level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            return;
        }

        /*
         * Исправляем как null, так и ошибочно сохранённый
         * ключ предыдущего измерения.
         */
        if (!CinematicDimensionManager.DIMENSION_KEY.equals(
                sceneDimensionKey
        )) {

            sceneDimensionKey =
                    CinematicDimensionManager.DIMENSION_KEY;

            OneBlockPlus.LOGGER.info(
                    "Cinematic narration timeline bound to cinematic_world."
            );
        }
    }
}