package net.foxmediax.oneblockplus.client;

import com.sighs.apricityui.init.Document;
import com.sighs.apricityui.init.Element;
import com.sighs.apricityui.screen.ApricityScreen;

import net.minecraft.client.Minecraft;

public final class CinematicLoadingScreen extends ApricityScreen {

    private static final String HTML_PATH =
            "screens/cinematic_loading.html";

    private static final int TICKS_PER_STAGE = 50;

    private static final String INITIAL_TITLE =
            "Загрузка игры";

    private static final String INITIAL_SUBTITLE =
            "ПОДГОТОВКА ИГРОВОГО МИРА";

    private static final LoadingStage[] CINEMATIC_STAGES = {

            new LoadingStage(
                    "Подготовка отдельного мира",
                    "ЗАГРУЗКА КИНЕМАТОГРАФИЧЕСКОГО ИЗМЕРЕНИЯ"
            ),

            new LoadingStage(
                    "Генерация мира",
                    "ЗАГРУЗКА И ПОДГОТОВКА ЧАНКОВ"
            ),

            new LoadingStage(
                    "Анализ ландшафта",
                    "ОПРЕДЕЛЕНИЕ БИОМА И ЕСТЕСТВЕННОГО РЕЛЬЕФА"
            ),

            new LoadingStage(
                    "Подготовка поверхности",
                    "ФОРМИРОВАНИЕ И ОЧИСТКА ТЕРРИТОРИИ"
            ),

            new LoadingStage(
                    "Создание деревни",
                    "РАЗМЕЩЕНИЕ ДОМОВ И ДОРОГ"
            ),

            new LoadingStage(
                    "Подготовка окружения",
                    "УСТАНОВКА РАСТИТЕЛЬНОСТИ И ЖИТЕЛЕЙ"
            ),

            new LoadingStage(
                    "Подготовка мира",
                    "УДАЛЕНИЕ ВОДЫ И СЛУЖЕБНЫХ БЛОКОВ"
            ),

            new LoadingStage(
                    "Завершение загрузки",
                    "ПОДГОТОВКА КИНЕМАТОГРАФИЧЕСКОЙ КАМЕРЫ"
            )
    };

    private record LoadingStage(
            String title,
            String subtitle
    ) {
    }

    private boolean cinematicPreparation;

    private int preparationTicks;

    private int lastDisplayedStage = -1;

    public CinematicLoadingScreen() {

        this(false);
    }

    public CinematicLoadingScreen(
            boolean cinematicPreparation
    ) {

        super(HTML_PATH);

        /*
         * Сервер обязан продолжать работу,
         * пока игрок находится на экране загрузки.
         */
        setPauseGame(false);

        setShowDefaultBackground(false);

        this.cinematicPreparation =
                cinematicPreparation;
    }

    /*
     * ==============================================
     * ПЕРЕХОД НА ЭТАП КИНЕМАТОГРАФИЧЕСКОГО МИРА
     * ==============================================
     */

    public static void showCinematicPreparation(
            Minecraft client
    ) {

        if (client == null) {
            return;
        }

        client.execute(() -> {

            if (client.screen instanceof CinematicLoadingScreen screen) {

                screen.enableCinematicPreparation();

            } else {

                /*
                 * Если Minecraft закрыл экран при смене
                 * измерения, создаём его заново сразу
                 * в режиме подготовки кат-сцены.
                 */
                client.setScreen(
                        new CinematicLoadingScreen(true)
                );
            }
        });
    }

    private void enableCinematicPreparation() {

        if (cinematicPreparation) {
            return;
        }

        cinematicPreparation = true;

        preparationTicks = 0;

        lastDisplayedStage = -1;

        updateLoadingState();
    }

    /*
     * ==============================================
     * ОБНОВЛЕНИЕ ЭТАПОВ
     * ==============================================
     */

    @Override
    public void tick() {

        super.tick();

        if (!cinematicPreparation) {
            return;
        }

        preparationTicks++;

        int stageIndex =
                Math.min(
                        preparationTicks / TICKS_PER_STAGE,
                        CINEMATIC_STAGES.length - 1
                );

        if (stageIndex == lastDisplayedStage) {
            return;
        }

        lastDisplayedStage = stageIndex;

        updateLoadingState();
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

        Element title =
                document.getElementById("loading-title");

        Element subtitle =
                document.getElementById("loading-subtitle");

        if (!cinematicPreparation) {

            setText(
                    title,
                    INITIAL_TITLE
            );

            setText(
                    subtitle,
                    INITIAL_SUBTITLE
            );

            document.body.setAttribute(
                    "data-mode",
                    "initial"
            );

            return;
        }

        int stageIndex =
                Math.min(
                        preparationTicks / TICKS_PER_STAGE,
                        CINEMATIC_STAGES.length - 1
                );

        LoadingStage stage =
                CINEMATIC_STAGES[stageIndex];

        setText(
                title,
                stage.title()
        );

        setText(
                subtitle,
                stage.subtitle()
        );

        document.body.setAttribute(
                "data-mode",
                "cinematic"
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

    /*
     * ==============================================
     * СОСТОЯНИЕ
     * ==============================================
     */

    public boolean isCinematicPreparation() {
        return cinematicPreparation;
    }

    public static boolean isVisible() {

        return Minecraft.getInstance().screen
                instanceof CinematicLoadingScreen;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}