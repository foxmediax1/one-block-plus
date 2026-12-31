package net.foxmediax.oneblockplus.client;

import com.sighs.apricityui.init.Document;
import com.sighs.apricityui.init.Element;
import com.sighs.apricityui.screen.ApricityScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.LevelLoadTracker;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class DimensionLoadingScreen extends ApricityScreen {

    private static final String HTML_PATH =
            "screens/dimension_loading.html";

    private static final int CHUNK_RADIUS = 2;

    private static final int EXPECTED_CHUNKS =
            (CHUNK_RADIUS * 2 + 1)
                    * (CHUNK_RADIUS * 2 + 1);

    private static final int REQUIRED_CHUNKS =
            EXPECTED_CHUNKS;

    private static final int MIN_DISPLAY_TICKS = 18;

    private static final int READY_HOLD_TICKS = 8;

    private static final int MAX_WAIT_TICKS = 3600;

    private static final int DOCUMENT_UPDATE_INTERVAL = 2;

    private final ClientLevel targetLevel;

    private final LevelLoadTracker loadTracker;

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
            boolean firstWorldEntry,
            LevelLoadTracker loadTracker
    ) {

        super(HTML_PATH);

        setPauseGame(false);
        setShowDefaultBackground(false);

        this.targetLevel = level;
        this.firstWorldEntry = firstWorldEntry;
        this.loadTracker = loadTracker;

        this.profile = getProfile(
                level.dimension()
        );
    }

    /*
     * ==============================================
     * ОТКРЫТИЕ ЭКРАНА ИЗ ПЕРЕХОДА МЕЖДУ МИРАМИ
     * ==============================================
     */

    public static void showForTransition(
            Minecraft client,
            ClientLevel level,
            boolean firstWorldEntry,
            LevelLoadTracker loadTracker
    ) {

        if (client == null || level == null) {
            return;
        }

        client.setScreen(
                new DimensionLoadingScreen(
                        level,
                        firstWorldEntry,
                        loadTracker
                )
        );

        OneBlockPlus.LOGGER.info(
                "Dimension loading screen opened. Dimension: {}. First world entry: {}. LevelLoadTracker available: {}.",
                level.dimension().identifier(),
                firstWorldEntry,
                loadTracker != null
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

        if (client.level != targetLevel
                || client.player == null) {
            return 0;
        }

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
     * ПРОГРЕСС
     * ==============================================
     */

    private float calculateProgress() {

        float chunkProgress =
                loadedChunks / (float) EXPECTED_CHUNKS;

        float serverProgress = 0.0F;

        if (loadTracker != null
                && loadTracker.hasProgress()) {

            serverProgress =
                    loadTracker.serverProgress();
        }

        float progress =
                Math.max(
                        chunkProgress,
                        serverProgress
                );

        /*
         * Не показываем 100%, пока клиентская территория
         * и серверная подготовка действительно не завершены.
         */
        boolean ready =
                loadedChunks >= REQUIRED_CHUNKS
                        && loadTracker != null
                        && loadTracker.isLevelReady();

        if (!ready) {
            progress = Math.min(progress, 0.98F);
        }

        return Math.clamp(
                progress,
                0.0F,
                1.0F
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

        Minecraft client =
                Minecraft.getInstance();

        /*
         * Важный момент:
         *
         * Мы не закрываем экран, если игрок или ClientLevel
         * ещё не появились.
         *
         * Это нормальный этап подключения к миру.
         */

        ageTicks++;

        /*
         * LevelLoadingScreen больше не является активным,
         * поэтому продолжаем обновлять его LevelLoadTracker
         * самостоятельно.
         */
        if (loadTracker != null) {
            loadTracker.tickClientLoad();
        }

        loadedChunks =
                calculateLoadedChunks(client);

        boolean clientLevelReady =
                client.level == targetLevel
                        && client.player != null;

        boolean trackerReady =
                loadTracker == null
                        || loadTracker.isLevelReady();

        boolean chunksReady =
                loadedChunks >= REQUIRED_CHUNKS;

        if (clientLevelReady
                && trackerReady
                && chunksReady) {

            readyTicks++;

        } else {

            readyTicks = 0;
        }

        int progress =
                Math.round(
                        calculateProgress() * 100.0F
                );

        boolean progressChanged =
                progress != lastDisplayedProgress;

        if (progressChanged) {
            lastDisplayedProgress = progress;
        }

        if (progressChanged
                || ageTicks <= 2
                || ageTicks % DOCUMENT_UPDATE_INTERVAL == 0) {

            updateDocument();
        }

        boolean territoryReady =
                readyTicks >= READY_HOLD_TICKS;

        boolean minimumDisplayPassed =
                ageTicks >= MIN_DISPLAY_TICKS;

        if (territoryReady && minimumDisplayPassed) {

            closeLoadingScreen(
                    client,
                    "server and client territory ready"
            );

            return;
        }

        /*
         * Предохранитель от зависания.
         *
         * Не закрываем экран, пока новый мир ещё
         * не стал текущим клиентским уровнем.
         */
        if (ageTicks >= MAX_WAIT_TICKS
                && clientLevelReady) {

            OneBlockPlus.LOGGER.warn(
                    "Dimension loading timeout. Dimension: {}. Loaded chunks: {}/{}. Tracker ready: {}.",
                    targetLevel.dimension().identifier(),
                    loadedChunks,
                    EXPECTED_CHUNKS,
                    trackerReady
            );

            closeLoadingScreen(
                    client,
                    "loading timeout fallback"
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

        float progressValue =
                calculateProgress();

        int progress =
                Math.round(
                        progressValue * 100.0F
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

        boolean trackerReady =
                loadTracker == null
                        || loadTracker.isLevelReady();

        boolean territoryReady =
                loadedChunks >= REQUIRED_CHUNKS
                        && trackerReady;

        setText(
                status,
                territoryReady
                        ? "ТЕРРИТОРИЯ ГОТОВА"
                        : "ЗАГРУЗКА И ПОДГОТОВКА ТЕРРИТОРИИ"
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
                String.valueOf(territoryReady)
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