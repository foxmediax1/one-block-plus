package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Управляет общей последовательностью уничтожения
 * кинематографического мира.
 *
 * Переходы между этапами зависят от фактического
 * состояния менеджеров разрушения.
 */
public final class CinematicApocalypseWorldManager {

    private static final Map<
            ResourceKey<Level>,
            ApocalypseSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicApocalypseWorldManager() {
    }

    private enum Stage {

        OUTER_SHATTER,

        CORE_SHATTER,

        WAIT_BEDROCK,

        BEDROCK_SPREAD,

        WAIT_SCULK,

        SCULK_SPREAD
    }

    private static final class ApocalypseSession {

        private final ServerLevel level;

        private Stage stage =
                Stage.OUTER_SHATTER;

        private boolean bedrockRequested;

        private boolean sculkRequested;

        private ApocalypseSession(
                ServerLevel level
        ) {
            this.level = level;
        }
    }

    /**
     * Регистрирует серверный обработчик один раз.
     */
    private static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicApocalypseWorldManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic apocalypse world manager registered."
        );
    }

    /**
     * Запускает полную последовательность разрушения.
     */
    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            OneBlockPlus.LOGGER.warn(
                    "Apocalypse sequence cancelled: wrong dimension."
            );

            return;
        }

        register();

        ResourceKey<Level> dimension =
                level.dimension();

        if (SESSIONS.containsKey(dimension)) {

            OneBlockPlus.LOGGER.warn(
                    "Apocalypse sequence is already running."
            );

            return;
        }

        /*
         * Начинаем новый кеш исходной поверхности.
         */
        CinematicWorldSurfaceCache.begin(level);

        ApocalypseSession session =
                new ApocalypseSession(level);

        SESSIONS.put(
                dimension,
                session
        );

        /*
         * Сначала уничтожается внешняя область.
         * Центральная деревня пока сохраняется.
         */
        CinematicWideWorldShatterManager.start(level);

        OneBlockPlus.LOGGER.info(
                "Apocalypse sequence started. Outer destruction is active."
        );
    }

    /**
     * Запрашивает глобальное распространение бедрока.
     *
     * Запрос сохраняется, даже если предыдущие этапы
     * ещё не завершились.
     */
    public static void requestBedrock(ServerLevel level) {

        ApocalypseSession session =
                SESSIONS.get(level.dimension());

        if (session == null) {

            OneBlockPlus.LOGGER.warn(
                    "Bedrock spread request ignored: apocalypse sequence is not active."
            );

            return;
        }

        session.bedrockRequested = true;

        OneBlockPlus.LOGGER.info(
                "Global bedrock spread requested."
        );

        if (session.stage == Stage.WAIT_BEDROCK) {
            startBedrockWave(session);
        }
    }

    /**
     * Запрашивает глобальное распространение скалка.
     *
     * Скалк не начнёт распространяться раньше бедрока.
     */
    public static void requestSculk(ServerLevel level) {

        ApocalypseSession session =
                SESSIONS.get(level.dimension());

        if (session == null) {

            OneBlockPlus.LOGGER.warn(
                    "Sculk spread request ignored: apocalypse sequence is not active."
            );

            return;
        }

        session.sculkRequested = true;

        OneBlockPlus.LOGGER.info(
                "Global sculk spread requested."
        );

        if (session.stage == Stage.WAIT_SCULK) {
            startSculkWave(session);
        }
    }

    /**
     * Основной серверный цикл последовательности.
     */
    private static void tick(MinecraftServer server) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                ApocalypseSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            ApocalypseSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                stopSession(session);

                iterator.remove();

                continue;
            }

            switch (session.stage) {

                case OUTER_SHATTER ->
                        tickOuterShatter(session);

                case CORE_SHATTER ->
                        tickCoreShatter(session);

                case WAIT_BEDROCK ->
                        tickWaitBedrock(session);

                case BEDROCK_SPREAD ->
                        tickBedrockSpread(session);

                case WAIT_SCULK ->
                        tickWaitSculk(session);

                case SCULK_SPREAD -> {

                    if (tickSculkSpread(session)) {
                        iterator.remove();
                    }
                }
            }
        }
    }

    /**
     * Ожидает завершения внешней области.
     */
    private static void tickOuterShatter(
            ApocalypseSession session
    ) {

        if (CinematicWideWorldShatterManager.isRunning(
                session.level
        )) {
            return;
        }

        /*
         * Сохраняем высоты центральной области,
         * пока деревня ещё существует.
         *
         * Обрабатываются только уже загруженные чанки.
         */
        CinematicWorldSurfaceCache.captureRange(
                session.level,
                -112,
                79,
                -96,
                95
        );

        /*
         * После внешней области уничтожаем центральную деревню.
         */
        CinematicWorldShatterManager.start(
                session.level
        );

        session.stage =
                Stage.CORE_SHATTER;

        OneBlockPlus.LOGGER.info(
                "Outer world destruction completed. Central village destruction started."
        );
    }

    /**
     * Ждёт фактического завершения центрального разрушения.
     */
    private static void tickCoreShatter(
            ApocalypseSession session
    ) {

        if (CinematicWorldShatterManager.isRunning(
                session.level
        )) {
            return;
        }

        if (session.bedrockRequested) {

            startBedrockWave(session);

        } else {

            session.stage =
                    Stage.WAIT_BEDROCK;
        }
    }

    /**
     * Ожидает запроса на начало бедроковой волны.
     */
    private static void tickWaitBedrock(
            ApocalypseSession session
    ) {

        if (session.bedrockRequested) {
            startBedrockWave(session);
        }
    }

    /**
     * Запускает глобальную волну бедрока.
     */
    private static void startBedrockWave(
            ApocalypseSession session
    ) {

        if (session.stage == Stage.BEDROCK_SPREAD
                || session.stage == Stage.SCULK_SPREAD) {
            return;
        }

        session.stage =
                Stage.BEDROCK_SPREAD;

        CinematicWideWorldCorruptionManager.startBedrock(
                session.level
        );

        OneBlockPlus.LOGGER.info(
                "Global bedrock wave started after terrain destruction."
        );
    }

    /**
     * Ждёт фактического завершения бедроковой волны.
     */
    private static void tickBedrockSpread(
            ApocalypseSession session
    ) {

        if (CinematicWideWorldCorruptionManager.isBedrockRunning(
                session.level
        )) {
            return;
        }

        if (session.sculkRequested) {

            startSculkWave(session);

        } else {

            session.stage =
                    Stage.WAIT_SCULK;
        }
    }

    /**
     * Ожидает запроса на начало скалковой волны.
     */
    private static void tickWaitSculk(
            ApocalypseSession session
    ) {

        if (session.sculkRequested) {
            startSculkWave(session);
        }
    }

    /**
     * Запускает глобальную волну скалка.
     */
    private static void startSculkWave(
            ApocalypseSession session
    ) {

        if (session.stage == Stage.SCULK_SPREAD) {
            return;
        }

        session.stage =
                Stage.SCULK_SPREAD;

        CinematicWideWorldCorruptionManager.startSculk(
                session.level
        );

        OneBlockPlus.LOGGER.info(
                "Global sculk wave started after bedrock wave."
        );
    }

    /**
     * Ждёт фактического завершения скалковой волны.
     */
    private static boolean tickSculkSpread(
            ApocalypseSession session
    ) {

        if (CinematicWideWorldCorruptionManager.isSculkRunning(
                session.level
        )) {
            return false;
        }

        CinematicWorldSurfaceCache.clear(
                session.level
        );

        OneBlockPlus.LOGGER.info(
                "Apocalypse sequence completed. Surface cache released."
        );

        return true;
    }

    /**
     * Останавливает все этапы одной сессии.
     */
    private static void stopSession(
            ApocalypseSession session
    ) {

        ServerLevel level =
                session.level;

        CinematicWideWorldShatterManager.stop(level);

        CinematicWorldShatterManager.stop(level);

        CinematicWideWorldCorruptionManager.stopBedrock(level);

        CinematicWideWorldCorruptionManager.stopSculk(level);

        CinematicWorldSurfaceCache.clear(level);

        OneBlockPlus.LOGGER.info(
                "Apocalypse sequence stopped."
        );
    }

    /**
     * Останавливает всю последовательность.
     */
    public static void stop(ServerLevel level) {

        ApocalypseSession session =
                SESSIONS.remove(level.dimension());

        if (session == null) {
            return;
        }

        stopSession(session);
    }

    /**
     * Останавливает только бедроковую волну.
     */
    public static void stopBedrock(ServerLevel level) {

        CinematicWideWorldCorruptionManager.stopBedrock(
                level
        );
    }

    /**
     * Останавливает только скалковую волну.
     */
    public static void stopSculk(ServerLevel level) {

        CinematicWideWorldCorruptionManager.stopSculk(
                level
        );
    }
}