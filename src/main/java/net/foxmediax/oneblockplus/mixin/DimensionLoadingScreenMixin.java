package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.player.LocalPlayer;

import net.foxmediax.oneblockplus.client.CinematicLoadingScreen;
import net.foxmediax.oneblockplus.client.DimensionLoadingScreen;
import net.foxmediax.oneblockplus.client.DeferredDimensionScreenManager;
import net.foxmediax.oneblockplus.client.WelcomeScreen;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class DimensionLoadingScreenMixin {

    @Shadow
    private LevelLoadTracker levelLoadTracker;

    @Unique
    private boolean oneblockplus$initialWorldEntry;

    @Unique
    private boolean oneblockplus$returningFromCinematic;

    @Inject(
            method = "startWaitingForNewLevel(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/gui/screens/LevelLoadingScreen$Reason;)V",
            at = @At("HEAD")
    )
    private void oneblockplus$captureWorldTransition(
            LocalPlayer player,
            ClientLevel level,
            LevelLoadingScreen.Reason reason,
            CallbackInfo ci
    ) {

        Minecraft client =
                Minecraft.getInstance();

        oneblockplus$initialWorldEntry =
                client.level == null;

        oneblockplus$returningFromCinematic =
                client.level != null
                        && client.level.dimension().equals(
                        CinematicDimensionManager.DIMENSION_KEY
                );
    }

    @Inject(
            method = "startWaitingForNewLevel(Lnet/minecraft/client/player/LocalPlayer;Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/gui/screens/LevelLoadingScreen$Reason;)V",
            at = @At("TAIL")
    )
    private void oneblockplus$replaceVanillaDimensionLoadingScreen(
            LocalPlayer player,
            ClientLevel level,
            LevelLoadingScreen.Reason reason,
            CallbackInfo ci
    ) {

        Minecraft client =
                Minecraft.getInstance();

        boolean firstWorldEntry =
                oneblockplus$initialWorldEntry;

        boolean returningFromCinematic =
                oneblockplus$returningFromCinematic;

        oneblockplus$initialWorldEntry = false;
        oneblockplus$returningFromCinematic = false;

        if (level == null) {
            return;
        }

        /*
         * Для входа в измерение катсцены сохраняем
         * специальный экран загрузки.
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
         * Возвращение из катсцены в игровой мир:
         * не показываем промежуточный экран загрузки.
         */
        if (returningFromCinematic) {

            client.setScreen(null);

            return;
        }

        /*
         * При первом входе сохраняем приветствие,
         * если оно успело открыться раньше загрузки.
         */
        if (client.screen instanceof WelcomeScreen welcomeScreen) {

            if (!firstWorldEntry) {
                return;
            }

            DeferredDimensionScreenManager.defer(
                    welcomeScreen
            );
        }

        /*
         * Не заменяем загрузку катсцены.
         */
        if (client.screen instanceof CinematicLoadingScreen) {
            return;
        }

        /*
         * Для остальных переходов оставляем
         * стандартный экран загрузки One Block+.
         */
        DimensionLoadingScreen.showForTransition(
                client,
                level,
                firstWorldEntry,
                levelLoadTracker
        );
    }
}