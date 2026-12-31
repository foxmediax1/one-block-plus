package net.foxmediax.oneblockplus.client;

import com.sighs.apricityui.init.Document;
import com.sighs.apricityui.init.Element;
import com.sighs.apricityui.screen.ApricityScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import net.foxmediax.oneblockplus.OneBlockPlus;
import net.foxmediax.oneblockplus.core.CinematicDimensionManager;

public final class DimensionLoadingScreen extends ApricityScreen {

    private static final String HTML_PATH =
            "screens/dimension_loading.html";

    /*
     * Радиус проверки загруженных чанков.
     *
     * 2 чанка во все стороны от игрока:
     * получается область 5 x 5 = 25 чанков.
     */
    private static final int CHUNK_RADIUS = 2;

    private static final int EXPECTED_CHUNKS =
            (CHUNK_RADIUS * 2 + 1)
                    * (CHUNK_RADIUS * 2 + 1);

    /*
     * Для завершения достаточно 21 из 25 чанков.
     * Это защищает экран от зависания из-за нескольких
     * недоступных крайних чанков.
     */
    private static final int REQUIRED_CHUNKS = EXPECTED_CHUNKS;

    /*
     * Минимальное время отображения экрана.
     */
    private static final int MIN_DISPLAY_TICKS = 18;

    /*
     * Сколько тиков территория должна оставаться готовой,
     * прежде чем экран закроется.
     */
    private static final int READY_HOLD_TICKS = 8;

    /*
     * Защита от бесконечного ожидания.
     */
    private static final int MAX_WAIT_TICKS = 900;

    private static final int DOCUMENT_UPDATE_INTERVAL = 2;

    /*
     * Последнее измерение, которое обнаружил клиент.
     */
    private static ClientLevel observedLevel;

    private final ClientLevel targetLevel;

    private final DimensionProfile profile;

    private final boolean firstWorldEntry;

    private int ageTicks;

    private int readyTicks;

    private int loadedChunks;

    private int lastDisplayedProgress = -1;

    private record DimensionProfile(
            String theme,
            String dimensionLabel,
            String initialTitle,
            String transitionTitle,
            String subtitle,
            String footer
    ) {
    }

    public DimensionLoadingScreen(
            ClientLevel level,
            boolean firstWorldEntry
    ) {

        super(HTML_PATH);

        setPauseGame(false);
        setShowDefaultBackground(false);

        this.targetLevel = level;
        this.firstWorldEntry = firstWorldEntry;

        this.profile = getProfile(
                level.dimension()
        );

        updateDocument();
    }

    /*
     * ==============================================
     * ОБНАРУЖЕНИЕ ВХОДА В ИЗМЕРЕНИЕ
     * ==============================================
     */

    public static void handleClientTick(
            Minecraft client
    ) {

        if (client == null) {
            return;
        }

        /*
         * Сбрасываем состояние после выхода
         * из мира в главное меню.
         *
         * Во время коротких промежуточных состояний
         * перехода между измерениями не сбрасываем
         * наблюдаемое измерение, пока игрок существует.
         */
        if (client.level == null
                && client.player == null) {

            observedLevel = null;

            if (client.screen instanceof DimensionLoadingScreen) {
                client.setScreen(null);
            }

            return;
        }

        if (client.level == null
                || client.player == null) {
            return;
        }

        ClientLevel currentLevel =
                client.level;

        /*
         * Измерение и объект уровня не изменились.
         * Значит, новый экран не требуется.
         */
        if (observedLevel == currentLevel) {
            return;
        }

        boolean firstEntry =
                observedLevel == null;

        observedLevel = currentLevel;

        /*
         * Для кат-сцены уже существует отдельный экран.
         *
         * Не заменяем его общим загрузочным экраном.
         */
        if (currentLevel.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            if (client.screen instanceof DimensionLoadingScreen) {
                client.setScreen(null);
            }

            return;
        }

        /*
         * Не вмешиваемся в приветственный экран.
         */
        if (client.screen instanceof WelcomeScreen
                || client.screen instanceof CinematicLoadingScreen) {
            return;
        }

        /*
         * Показываем экран для нового уровня.
         *
         * Это срабатывает:
         * - при первом входе в мир;
         * - при повторном входе в сохранённый мир;
         * - при переходе в Незер;
         * - при переходе в Энд;
         * - при возвращении в Верхний мир;
         * - при пересоздании ClientLevel после респавна.
         */
        client.setScreen(
                new DimensionLoadingScreen(
                        currentLevel,
                        firstEntry
                )
        );

        OneBlockPlus.LOGGER.info(
                "Dimension loading screen opened. Dimension: {}. First world entry: {}.",
                currentLevel.dimension().identifier(),
                firstEntry
        );
    }

    /*
     * ==============================================
     * ПРОФИЛИ ИЗМЕРЕНИЙ
     * ==============================================
     */

    private static DimensionProfile getProfile(
            ResourceKey<Level> dimension
    ) {

        /*
         * ВЕРХНИЙ МИР
         */
        if (dimension.equals(Level.OVERWORLD)) {

            return new DimensionProfile(
                    "overworld",
                    "ВЕРХНИЙ МИР",
                    "Создание мира",
                    "Загрузка Верхнего мира",
                    "Подготавливаем ландшафт, растительность и территорию",
                    "ONE BLOCK+ · OVERWORLD"
            );
        }

        /*
         * НЕЗЕР
         */
        if (dimension.equals(Level.NETHER)) {

            return new DimensionProfile(
                    "nether",
                    "НЕЗЕР",
                    "Создание мира",
                    "Переход в Незер",
                    "Подготавливаем измерение и загружаем территорию",
                    "ONE BLOCK+ · THE NETHER"
            );
        }

        /*
         * ЭНД
         */
        if (dimension.equals(Level.END)) {

            return new DimensionProfile(
                    "end",
                    "ЭНД",
                    "Создание мира",
                    "Переход в Энд",
                    "Загружаем острова и подготавливаем территорию",
                    "ONE BLOCK+ · THE END"
            );
        }

        /*
         * ПРОИЗВОЛЬНОЕ ИЗМЕРЕНИЕ
         *
         * Поддержка других измерений, включая
         * добавленные другими модами.
         */
        String identifier =
                dimension.identifier().toString();

        int separator =
                identifier.indexOf(':');

        String name =
                separator >= 0
                        ? identifier.substring(separator + 1)
                        : identifier;

        name = name.replace('_', ' ')
                .toUpperCase(java.util.Locale.ROOT);

        return new DimensionProfile(
                "custom",
                name,
                "Создание мира",
                "Загрузка территории",
                "Подготавливаем измерение и получаем данные чанков",
                "ONE BLOCK+ · " + identifier.toUpperCase(
                        java.util.Locale.ROOT
                )
        );
    }

    /*
     * ==============================================
     * ПРОВЕРКА ЗАГРУЗКИ ЧАНКОВ
     * ==============================================
     */

    private int calculateLoadedChunks(
            Minecraft client
    ) {

        if (client.level == null
                || client.player == null
                || client.level != targetLevel) {
            return 0;
        }

        /*
         * Используем координаты текущего игрока.
         * Math.floorDiv правильно работает и с отрицательными
         * координатами измерения.
         */
        int centerChunkX =
                Math.floorDiv(
                        client.player.blockPosition().getX(),
                        16
                );

        int centerChunkZ =
                Math.floorDiv(
                        client.player.blockPosition().getZ(),
                        16
                );

        int loaded = 0;

        /*
         * Проверяем 25 чанков вокруг игрока.
         *
         * hasChunk проверяет уже полученные клиентом чанки
         * и не запускает дополнительную генерацию.
         */
        for (int offsetX = -CHUNK_RADIUS;
             offsetX <= CHUNK_RADIUS;
             offsetX++) {

            for (int offsetZ = -CHUNK_RADIUS;
                 offsetZ <= CHUNK_RADIUS;
                 offsetZ++) {

                if (targetLevel.getChunkSource().hasChunk(
                        centerChunkX + offsetX,
                        centerChunkZ + offsetZ
                )) {

                    loaded++;
                }
            }
        }

        return loaded;
    }

    /*
     * ==============================================
     * ОБНОВЛЕНИЕ ЭКРАНА
     * ==============================================
     */

    @Override
    public void tick() {

        super.tick();

        Minecraft client =
                Minecraft.getInstance();

        /*
         * Экран относится к старому объекту ClientLevel.
         * При переходе между измерениями его уже заменил
         * новый экран, поэтому ничего не делаем.
         */
        if (client.level != targetLevel
                || client.player == null) {
            return;
        }

        ageTicks++;

        loadedChunks =
                calculateLoadedChunks(client);

        if (loadedChunks >= REQUIRED_CHUNKS) {
            readyTicks++;
        } else {
            readyTicks = 0;
        }

        int progress =
                Math.round(
                        loadedChunks
                                / (float) EXPECTED_CHUNKS
                                * 100.0F
                );

        boolean progressChanged =
                progress != lastDisplayedProgress;

        if (progressChanged) {
            lastDisplayedProgress = progress;
        }

        /*
         * Не обновляем ApricityUI без необходимости.
         */
        if (progressChanged
                || ageTicks <= 2
                || ageTicks % DOCUMENT_UPDATE_INTERVAL == 0) {

            updateDocument();
        }

        /*
         * Территория готова.
         */
        boolean territoryReady =
                readyTicks >= READY_HOLD_TICKS;

        boolean minimumDisplayPassed =
                ageTicks >= MIN_DISPLAY_TICKS;

        if (territoryReady && minimumDisplayPassed) {

            closeLoadingScreen(
                    client,
                    "required chunks received"
            );

            return;
        }

        /*
         * Защита от вечной загрузки.
         *
         * В нормальном случае экран закроется значительно раньше.
         */
        if (ageTicks >= MAX_WAIT_TICKS) {

            OneBlockPlus.LOGGER.warn(
                    "Dimension loading timeout. Dimension: {}. Loaded chunks: {}/{}.",
                    targetLevel.dimension().identifier(),
                    loadedChunks,
                    EXPECTED_CHUNKS
            );

            closeLoadingScreen(
                    client,
                    "loading timeout"
            );
        }
    }

    /*
     * ==============================================
     * ОБНОВЛЕНИЕ HTML
     * ==============================================
     */

    private void updateDocument() {

        Document document =
                getLinkedDocument();

        if (document == null
                || !document.isActive()
                || document.body == null) {
            return;
        }

        Element title =
                document.getElementById(
                        "loading-title"
                );

        Element dimension =
                document.getElementById(
                        "loading-dimension"
                );

        Element subtitle =
                document.getElementById(
                        "loading-subtitle"
                );

        Element progressText =
                document.getElementById(
                        "loading-progress-text"
                );

        Element progressFill =
                document.getElementById(
                        "loading-progress-fill"
                );

        Element status =
                document.getElementById(
                        "loading-status"
                );

        setText(
                title,
                firstWorldEntry
                        ? profile.initialTitle()
                        : profile.transitionTitle()
        );

        setText(
                dimension,
                profile.dimensionLabel()
        );

        setText(
                subtitle,
                profile.subtitle()
        );

        setText(
                progressText,
                "ЗАГРУЖЕНО ЧАНКОВ: "
                        + loadedChunks
                        + " / "
                        + EXPECTED_CHUNKS
        );

        int progress =
                Math.round(
                        loadedChunks
                                / (float) EXPECTED_CHUNKS
                                * 100.0F
                );

        setText(
                document.getElementById(
                        "loading-progress-percentage"
                ),
                progress + "%"
        );

        if (progressFill != null) {

            progressFill.setAttribute(
                    "style",
                    "width: " + progress + "%;"
            );
        }

        setText(
                status,
                loadedChunks >= REQUIRED_CHUNKS
                        ? "ТЕРРИТОРИЯ ПОЧТИ ГОТОВА"
                        : "ПОЛУЧЕНИЕ ДАННЫХ ТЕРРИТОРИИ"
        );

        setText(
                document.getElementById(
                        "loading-footer"
                ),
                profile.footer()
        );

        document.body.setAttribute(
                "data-theme",
                profile.theme()
        );

        document.body.setAttribute(
                "data-progress",
                String.valueOf(progress)
        );

        document.body.setAttribute(
                "data-ready",
                String.valueOf(
                        loadedChunks >= REQUIRED_CHUNKS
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
     * ЗАКРЫТИЕ
     * ==============================================
     */

    private void closeLoadingScreen(
            Minecraft client,
            String reason
    ) {

        if (client.screen != this) {
            return;
        }

        OneBlockPlus.LOGGER.info(
                "Dimension loading screen closed. Dimension: {}. Loaded chunks: {}/{}. Reason: {}.",
                targetLevel.dimension().identifier(),
                loadedChunks,
                EXPECTED_CHUNKS,
                reason
        );

        client.setScreen(null);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    public static boolean isVisible() {

        return Minecraft.getInstance().screen
                instanceof DimensionLoadingScreen;
    }
}