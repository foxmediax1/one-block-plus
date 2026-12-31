package net.foxmediax.oneblockplus.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class DeferredDimensionScreenManager {

    private static Screen pendingScreen;

    private DeferredDimensionScreenManager() {
    }

    /**
     * Откладывает открытие экрана, если сейчас
     * показывается загрузка территории.
     */
    public static boolean deferIfLoading(
            Minecraft client,
            Screen screen
    ) {

        if (client == null
                || screen == null
                || !(client.screen instanceof DimensionLoadingScreen)) {

            return false;
        }

        pendingScreen = screen;

        OneBlockPlus.LOGGER.info(
                "Screen deferred until dimension loading completes: {}.",
                screen.getClass().getSimpleName()
        );

        return true;
    }

    /**
     * Сохраняет уже открытый экран приветствия,
     * чтобы показать его после начальной загрузки.
     */
    public static void defer(
            Screen screen
    ) {

        if (screen == null) {
            return;
        }

        pendingScreen = screen;

        OneBlockPlus.LOGGER.info(
                "Existing screen deferred until dimension loading completes: {}.",
                screen.getClass().getSimpleName()
        );
    }

    /**
     * Показывает отложенный экран после закрытия загрузки.
     */
    public static void openPending(
            Minecraft client
    ) {

        if (client == null
                || client.screen != null
                || pendingScreen == null) {
            return;
        }

        Screen nextScreen = pendingScreen;

        pendingScreen = null;

        client.setScreen(nextScreen);

        OneBlockPlus.LOGGER.info(
                "Deferred screen opened: {}.",
                nextScreen.getClass().getSimpleName()
        );
    }
}