package net.foxmediax.oneblockplus.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.client.player.LocalPlayer;

import net.foxmediax.oneblockplus.client.CinematicLoadingScreen;
import net.foxmediax.oneblockplus.client.DimensionLoadingScreen;
import net.foxmediax.oneblockplus.client.WelcomeScreen;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class DimensionLoadingScreenMixin {

    /*
     * Используем настоящий загрузчик Minecraft.
     *
     * Он получает данные о подготовке клиентской
     * территории и состоянии загрузки уровня.
     */
    @Shadow
    private LevelLoadTracker levelLoadTracker;

    /*
     * --------------------------------------------------
     * ПЕРЕХВАТ ЗАГРУЗКИ НОВОГО ИЗМЕРЕНИЯ
     * --------------------------------------------------
     *
     * В Minecraft 26.1.2 Fabric используется именно
     * трёхаргументный метод startWaitingForNewLevel.
     *
     * Пятиаргументная версия не является методом
     * обычного Fabric Minecraft.
     */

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

        Minecraft client = Minecraft.getInstance();

        if (level == null) {
            return;
        }

        /*
         * --------------------------------------------------
         * СПЕЦИАЛЬНОЕ КИНЕМАТИЧЕСКОЕ ИЗМЕРЕНИЕ
         * --------------------------------------------------
         *
         * Для вступительной кат-сцены сохраняем
         * отдельный CinematicLoadingScreen.
         *
         * Обычный экран загрузки измерения здесь
         * использовать нельзя.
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
         * Не заменяем приветственный экран,
         * если он всё ещё открыт.
         */

        if (client.screen instanceof WelcomeScreen) {
            return;
        }

        /*
         * Не вмешиваемся в уже открытый экран
         * загрузки вступительной кат-сцены.
         */

        if (client.screen instanceof CinematicLoadingScreen) {
            return;
        }

        /*
         * При первом подключении client.level ещё
         * может отсутствовать.
         *
         * При обычном переходе между измерениями
         * старый уровень уже существует.
         */

        boolean firstWorldEntry =
                client.level == null;

        /*
         * Открываем собственный экран загрузки.
         *
         * Передаём тот же LevelLoadTracker,
         * который использует Minecraft.
         */

        DimensionLoadingScreen.showForTransition(
                client,
                level,
                firstWorldEntry,
                levelLoadTracker
        );
    }
}