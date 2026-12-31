package net.foxmediax.oneblockplus.client;

import com.sighs.apricityui.init.Document;
import com.sighs.apricityui.init.Element;
import com.sighs.apricityui.screen.ApricityScreen;

import net.minecraft.client.Minecraft;

import net.foxmediax.oneblockplus.core.CinematicFinalWaterCleanupManager;

public final class CinematicLoadingScreen extends ApricityScreen {

    private static final String HTML_PATH =
            "screens/cinematic_loading.html";

    private static final int TICKS_PER_STAGE = 32;

    private static final String INITIAL_TITLE =
            "Подготовка игрового мира";

    private static final String INITIAL_SUBTITLE =
            "ОЖИДАНИЕ ИГРОВОГО МИРА";

    private static final LoadingStage[] CINEMATIC_STAGES = {

            new LoadingStage(
                    "Подготовка отдельного мира",
                    "ЗАГРУЗКА КИНЕМАТОГРАФИЧЕСКОГО ИЗМЕРЕНИЯ"
            ),

            new LoadingStage(
                    "Генерация ландшафта",
                    "ЗАГРУЗКА И ПОДГОТОВКА ЧАНКОВ"
            ),

            new LoadingStage(
                    "Анализ поверхности",
                    "ОПРЕДЕЛЕНИЕ РЕЛЬЕФА И БИОМА"
            ),

            new LoadingStage(
                    "Подготовка территории",
                    "ФОРМИРОВАНИЕ ПЛОЩАДКИ ДЕРЕВНИ"
            ),

            new LoadingStage(
                    "Строительство деревни",
                    "РАЗМЕЩЕНИЕ ДОМОВ И ДОРОГ"
            ),

            new LoadingStage(
                    "Подготовка окружения",
                    "РАСТИТЕЛЬНОСТЬ И ЖИЗНЬ ДЕРЕВНИ"
            ),

            new LoadingStage(
                    "Завершение строительства",
                    "ПРОВЕРКА ПОСТРОЕК И ОКРУЖЕНИЯ"
            ),

            new LoadingStage(
                    "Подготовка камеры",
                    "ПРОВЕРКА КИНЕМАТОГРАФИЧЕСКОЙ СЦЕНЫ"
            ),

            new LoadingStage(
                    "Полное удаление воды",
                    "ОЧИСТКА ВСЕХ ЗАГРУЖЕННЫХ ЧАНКОВ В РАДИУСЕ 3000 БЛОКОВ"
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
         * Сервер продолжает работать,
         * пока игрок находится на экране загрузки.
         */
        setPauseGame(false);

        setShowDefaultBackground(false);

        this.cinematicPreparation =
                cinematicPreparation;

        if (cinematicPreparation) {

            CinematicFinalWaterCleanupManager.resetForNextRun();
        }
    }

    /*
     * ==============================================
     * ПОКАЗ ЭКРАНА ПОСЛЕ ТЕЛЕПОРТАЦИИ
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

        CinematicFinalWaterCleanupManager.resetForNextRun();

        updateLoadingState();
    }

    /*
     * ==============================================
     * ОПРЕДЕЛЕНИЕ ТЕКУЩЕГО ЭТАПА
     * ==============================================
     */

    private int getCurrentStageIndex() {

        /*
         * Девятый этап не зависит от таймера.
         *
         * Он появляется только при реальной очистке воды
         * либо после её завершения.
         */
        if (CinematicFinalWaterCleanupManager.isRunning()
                || CinematicFinalWaterCleanupManager.isComplete()) {

            return CINEMATIC_STAGES.length - 1;
        }

        /*
         * Первые восемь этапов показывают подготовку
         * измерения, территории, деревни и камеры.
         */
        return Math.min(
                preparationTicks / TICKS_PER_STAGE,
                CINEMATIC_STAGES.length - 2
        );
    }

    /*
     * ==============================================
     * ОБНОВЛЕНИЕ ЭКРАНА
     * ==============================================
     */

    @Override
    public void tick() {

        super.tick();

        if (!cinematicPreparation) {
            return;
        }

        /*
         * Камера уже запущена.
         * Закрываем загрузочный экран, чтобы он
         * не перекрывал вступительную сцену.
         */
        if (CinematicCameraController.isActive()) {

            Minecraft client =
                    Minecraft.getInstance();

            if (client.screen == this) {
                client.setScreen(null);
            }

            return;
        }

        preparationTicks++;

        int stageIndex =
                getCurrentStageIndex();

        boolean stageChanged =
                stageIndex != lastDisplayedStage;

        if (stageChanged) {
            lastDisplayedStage = stageIndex;
        }

        /*
         * Синхронизируем документ при смене этапа
         * и периодически обновляем процент очистки.
         */
        if (stageChanged || preparationTicks % 5 == 0) {
            updateLoadingState();
        }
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

        Element stageLabel =
                document.getElementById("loading-stage");

        if (!cinematicPreparation) {

            setText(
                    title,
                    INITIAL_TITLE
            );

            setText(
                    subtitle,
                    INITIAL_SUBTITLE
            );

            setText(
                    stageLabel,
                    "ПОДГОТОВКА"
            );

            document.body.setAttribute(
                    "data-mode",
                    "initial"
            );

            return;
        }

        int stageIndex =
                getCurrentStageIndex();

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

        String stageText =
                "ЭТАП "
                        + (stageIndex + 1)
                        + " / "
                        + CINEMATIC_STAGES.length;

        if (stageIndex == CINEMATIC_STAGES.length - 1) {

            int progress =
                    Math.round(
                            CinematicFinalWaterCleanupManager.getProgress()
                                    * 100.0F
                    );

            stageText +=
                    " · " + progress + "%";
        }

        setText(
                stageLabel,
                stageText
        );

        document.body.setAttribute(
                "data-mode",
                "cinematic"
        );

        document.body.setAttribute(
                "data-stage",
                String.valueOf(stageIndex + 1)
        );

        document.body.setAttribute(
                "data-progress",
                String.valueOf(
                        CinematicFinalWaterCleanupManager.getProgress()
                )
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