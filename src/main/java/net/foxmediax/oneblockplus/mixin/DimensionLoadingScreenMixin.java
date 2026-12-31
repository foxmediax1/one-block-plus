package net.foxmediax.oneblockplus.mixin;

import net.foxmediax.oneblockplus.client.CinematicLoadingScreen;
import net.foxmediax.oneblockplus.client.DimensionLoadingScreen;
import net.foxmediax.oneblockplus.client.WelcomeScreen;

import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.player.LocalPlayer;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class DimensionLoadingScreenMixin {

    /*
     * Сохраняем внутренний загрузчик Minecraft.
     *
     * Он обновляет состояние получения чанков
     * и готовность клиентского мира.
     */
    @Shadow
    private LevelLoadTracker levelLoadTracker;

    /*
     * ==============================================
     * ЗАМЕНА СТАНДАРТНОГО ЭКРАНА ЗАГРУЗКИ
     * ==============================================
     */

    @Inject(
            method = "startWaitingForNewLevel(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/gui/screens/LevelLoadingScreen$Reason;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/resources/ResourceKey;)V",
            at = @At("TAIL")
    )
    private void oneblockplus$replaceVanillaDimensionLoadingScreen(
            LocalPlayer player,
            ClientLevel level,
            LevelLoadingScreen.Reason reason,
            ResourceKey<Level> toDimension,
            ResourceKey<Level> fromDimension,
            CallbackInfo ci
    ) {

        Minecraft client =
                Minecraft.getInstance();

        if (level == null) {
            return;
        }

        /*
         * КИНЕМАТОГРАФИЧЕСКОЕ ИЗМЕРЕНИЕ
         *
         * Для него уже предусмотрен отдельный экран.
         * Не заменяем его общим интерфейсом.
         */
        if (level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            if (!(client.screen instanceof CinematicLoadingScreen)) {

                client.setScreen(
                        new CinematicLoadingScreen()
                );
            }

            return;
        }

        /*
         * Не заменяем приветственное окно.
         */
        if (client.screen instanceof WelcomeScreen) {
            return;
        }

        /*
         * Для всех остальных измерений используем
         * собственный экран One Block+.
         *
         * fromDimension == null означает первое
         * подключение к игровому миру.
         */
        boolean firstWorldEntry =
                fromDimension == null;

        DimensionLoadingScreen.showForTransition(
                client,
                level,
                firstWorldEntry,
                levelLoadTracker
        );
    }
}