package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.foxmediax.oneblockplus.client.CinematicNarrationHud;

import net.foxmediax.oneblockplus.core.CinematicBedrockSequenceManager;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import net.foxmediax.oneblockplus.client.CinematicSkyColorController;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CinematicNarrationHud.class)
public abstract class CinematicSceneOrchestrationMixin {

    /**
     * Вместо непосредственного создания бедрока
     * запускаем последовательность схождения эндерменов.
     */
    @Inject(
            method = "startBedrockCluster",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void oneblockplus$startEndermanConvergence(
            CallbackInfo ci
    ) {

        Minecraft client =
                Minecraft.getInstance();

        MinecraftServer server =
                client.getSingleplayerServer();

        if (server == null) {
            return;
        }

        server.execute(() -> {

            ServerLevel level =
                    server.getLevel(
                            CinematicDimensionManager.DIMENSION_KEY
                    );

            if (level == null) {

                return;
            }

            CinematicBedrockSequenceManager.start(level);
        });

        /*
         * Не позволяем старому методу
         * создавать бедрок одновременно с эндерменами.
         */
        ci.cancel();
    }

    /**
     * Запускает и останавливает апокалиптическое
     * окрашивание неба синхронно с кат-сценой.
     */
    @Inject(
            method = "tick",
            at = @At("HEAD")
    )
    private static void oneblockplus$updateSkyColor(
            boolean cinematicActive,
            CallbackInfo ci
    ) {

        CinematicSkyColorController.tick(
                cinematicActive
        );
    }
}