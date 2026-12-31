package net.foxmediax.oneblockplus.client;

import com.sighs.apricityui.init.Document;
import com.sighs.apricityui.init.Element;
import com.sighs.apricityui.screen.ApricityScreen;

import net.minecraft.client.Minecraft;

public final class OneBlockStartupLoadingScreen extends ApricityScreen {

    private static final String HTML_PATH =
            "screens/startup_loading.html";

    private static final int DISPLAY_TICKS = 60;

    private static boolean displayedThisSession;

    private static final LoadingStage[] STAGES = {

            new LoadingStage(
                    "Подготавливаем игровой интерфейс",
                    "ИНИЦИАЛИЗАЦИЯ ONE BLOCK+"
            ),

            new LoadingStage(
                    "Загружаем компоненты",
                    "ПОДГОТОВКА ГРАФИКИ И ИНТЕРФЕЙСА"
            ),

            new LoadingStage(
                    "Добро пожаловать",
                    "ONE BLOCK+ ГОТОВ К ЗАПУСКУ"
            )
    };

    private record LoadingStage(
            String title,
            String subtitle
    ) {
    }

    private int ticks;
    private int currentStage = -1;

    public OneBlockStartupLoadingScreen() {

        super(HTML_PATH);

        setPauseGame(true);
        setShowDefaultBackground(false);
    }

    /**
     * Возвращает true только при первом запуске заставки
     * в текущей сессии клиента.
     */
    public static boolean markFirstDisplay() {

        if (displayedThisSession) {
            return false;
        }

        displayedThisSession = true;

        return true;
    }

    @Override
    public void tick() {

        super.tick();

        ticks++;

        int nextStage =
                Math.min(
                        ticks / 20,
                        STAGES.length - 1
                );

        if (nextStage != currentStage) {

            currentStage = nextStage;

            updateLoadingState();
        }

        /*
         * Заставка плавно завершается и открывает меню.
         */
        if (ticks >= DISPLAY_TICKS) {

            Minecraft client =
                    Minecraft.getInstance();

            if (client.screen == this) {

                client.setScreen(
                        new OneBlockMainMenuScreen()
                );
            }
        }
    }

    private void updateLoadingState() {

        Document document =
                getLinkedDocument();

        if (document == null
                || !document.isActive()
                || document.body == null) {
            return;
        }

        LoadingStage stage =
                STAGES[currentStage];

        setText(
                document.getElementById("loading-title"),
                stage.title()
        );

        setText(
                document.getElementById("loading-subtitle"),
                stage.subtitle()
        );

        Element stageLabel =
                document.getElementById("loading-stage");

        setText(
                stageLabel,
                "ЭТАП "
                        + (currentStage + 1)
                        + " / "
                        + STAGES.length
        );

        document.body.setAttribute(
                "data-stage",
                String.valueOf(currentStage + 1)
        );
    }

    private static void setText(
            Element element,
            String value
    ) {

        if (element != null) {
            element.setTextContent(value);
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}