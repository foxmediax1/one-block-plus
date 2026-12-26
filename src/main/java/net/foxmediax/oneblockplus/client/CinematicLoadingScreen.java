package net.foxmediax.oneblockplus.client;

import com.sighs.apricityui.screen.ApricityScreen;

public final class CinematicLoadingScreen extends ApricityScreen {

    private static final String HTML_PATH =
            "screens/cinematic_loading.html";

    public CinematicLoadingScreen() {

        super(HTML_PATH);

        /*
         * Сервер обязан продолжать работу,
         * пока игрок видит экран загрузки.
         */
        setPauseGame(false);

        /*
         * Фон и анимация полностью определяются HTML.
         */
        setShowDefaultBackground(false);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}