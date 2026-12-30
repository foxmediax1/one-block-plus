package net.foxmediax.oneblockplus.client;

import com.sighs.apricityui.init.Document;
import com.sighs.apricityui.init.Element;
import com.sighs.apricityui.screen.ApricityScreen;

import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class CinematicLoadingScreen extends ApricityScreen {

    private static final String HTML_PATH =
            "screens/cinematic_loading.html";

    private static boolean chatFilterRegistered;

    /*
     * false — первоначальная загрузка.
     * true  — подготовка отдельного измерения.
     */
    private static volatile boolean cinematicPreparation;

    private boolean appliedCinematicPreparation;

    public CinematicLoadingScreen() {

        super(HTML_PATH);

        setPauseGame(false);
        setShowDefaultBackground(false);

        /*
         * Каждый новый экран начинает с первоначального состояния.
         * После телепортации Mixin переключит его на второй этап.
         */
        cinematicPreparation = false;
        appliedCinematicPreparation = false;

        registerLoadingChatFilter();
    }

    /*
     * ==============================================
     * ПЕРЕХОД КО ВТОРОМУ ЭТАПУ ЗАГРУЗКИ
     * ==============================================
     */

    public static void showCinematicPreparation(
            Minecraft client
    ) {

        cinematicPreparation = true;

        if (client == null) {
            return;
        }

        client.execute(() -> {

            if (client.screen instanceof CinematicLoadingScreen screen) {

                screen.updateLoadingState();
            }
        });
    }

    /*
     * ==============================================
     * ОБНОВЛЕНИЕ HTML
     * ==============================================
     */

    private void updateLoadingState() {

        Document document =
                getLinkedDocument();

        if (document == null
                || !document.isActive()
                || document.body == null) {
            return;
        }

        if (appliedCinematicPreparation == cinematicPreparation) {
            return;
        }

        Element title =
                document.getElementById("loading-title");

        Element subtitle =
                document.getElementById("loading-subtitle");

        if (cinematicPreparation) {

            if (title != null) {

                title.setTextContent(
                        "Подготовка отдельного мира"
                );
            }

            if (subtitle != null) {

                subtitle.setTextContent(
                        "ЗАГРУЗКА КИНЕМАТОГРАФИЧЕСКОГО ИЗМЕРЕНИЯ"
                );
            }

            document.body.setAttribute(
                    "data-mode",
                    "cinematic"
            );

        } else {

            if (title != null) {

                title.setTextContent(
                        "Загрузка игры"
                );
            }

            if (subtitle != null) {

                subtitle.setTextContent(
                        "ПОДГОТОВКА ИГРОВОГО МИРА"
                );
            }

            document.body.setAttribute(
                    "data-mode",
                    "initial"
            );
        }

        appliedCinematicPreparation =
                cinematicPreparation;
    }

    /*
     * ==============================================
     * ОБНОВЛЕНИЕ ЭКРАНА
     * ==============================================
     */

    @Override
    public void tick() {

        super.tick();

        /*
         * Если ApricityUI завершил загрузку HTML позже,
         * обновляем подписи при следующем тике.
         */
        updateLoadingState();
    }

    /*
     * ==============================================
     * ФИЛЬТР СООБЩЕНИЙ В ЧАТЕ
     * ==============================================
     */

    private static void registerLoadingChatFilter() {

        if (chatFilterRegistered) {
            return;
        }

        ClientReceiveMessageEvents.ALLOW_GAME.register(
                (message, overlay) -> {

                    Minecraft client =
                            Minecraft.getInstance();

                    /*
                     * Скрываем только сообщения One Block+
                     * и только пока открыт экран загрузки.
                     *
                     * Остальные сообщения игры не затрагиваются.
                     */
                    if (client.screen instanceof CinematicLoadingScreen) {

                        String text =
                                message.getString().stripLeading();

                        if (text.startsWith("One Block+:")) {
                            return false;
                        }
                    }

                    return true;
                }
        );

        chatFilterRegistered = true;
    }

    /*
     * ==============================================
     * СОСТОЯНИЕ ЭКРАНА
     * ==============================================
     */

    public static boolean isVisible() {

        return Minecraft.getInstance().screen
                instanceof CinematicLoadingScreen;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}