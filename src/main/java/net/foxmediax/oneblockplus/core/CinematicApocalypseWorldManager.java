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
 * Управляет последовательностью уничтожения
 * кинематографического мира.
 *
 * Сначала менеджер подготавливается.
 * Разрушение начинается только после повторного удара бедрока.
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

        WAIT_DESTRUCTION,

        SHATTERING,

        WAIT_BEDROCK,

        BEDROCK_SPREAD,

        WAIT_SCULK,

        SCULK_SPREAD
    }

    private static final class ApocalypseSession {

        private final ServerLevel level;

        private Stage stage =
                Stage.WAIT_DESTRUCTION;

        private boolean bedrockRequested;

        private boolean sculkRequested;

        private ApocalypseSession(ServerLevel level) {
            this.level = level;
        }
    }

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
     * Подготавливает последовательность катастрофы.
     *
     * Очистка мира пока не начинается.
     * Запросы бедрока и скалка будут сохранены.
     */
    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {
            OneBlockPlus.LOGGER.warn(
                    "Apocalypse preparation cancelled: wrong dimension."
            );

            return;
        }

        register();

        ResourceKey<Level> dimension =
                level.dimension();

        if (SESSIONS.containsKey(dimension)) {
            OneBlockPlus.LOGGER.warn(
                    "Apocalypse sequence is already prepared."
            );

            return;
        }

        /*
         * Сохраняем исходные высоты до начала разрушения.
         */
        CinematicWorldSurfaceCache.begin(level);

        ApocalypseSession session =
                new ApocalypseSession(level);

        SESSIONS.put(
                dimension,
                session
        );

        OneBlockPlus.LOGGER.info(
                "Apocalypse sequence prepared. Waiting for the second bedrock impact."
        );
    }

    /**
     * Запускает разрушение после фактического
     * завершения повторного удара бедрокового массива.
     */
    public static void beginDestruction(ServerLevel level) {

        ApocalypseSession session =
                SESSIONS.get(level.dimension());

        if (session == null) {

            OneBlockPlus.LOGGER.warn(
                    "World destruction ignored: apocalypse sequence is not prepared."
            );

            return;
        }

        if (session.stage != Stage.WAIT_DESTRUCTION) {
            return;
        }

        /*
         * Сначала сохраняем исходные высоты центральной деревни.
         * После этого оба менеджера могут очищать свои области
         * независимо друг от друга.
         */
        CinematicWorldSurfaceCache.captureRange(
                level,
                -112,
                79,
                -96,
                95
        );

        session.stage =
                Stage.SHATTERING;

        /*
         * Внешний менеджер пропускает центральные 12 x 12 чанков.
         */
        CinematicWideWorldShatterManager.start(level);

        /*
         * Центральный менеджер очищает только деревню.
         * Эти две области не пересекаются.
         */
        CinematicWorldShatterManager.start(level);

        OneBlockPlus.LOGGER.info(
                "Second bedrock impact confirmed. Outer and central world destruction started in parallel."
        );
    }

    /**
     * Запоминает запрос на распространение бедрока.
     *
     * Волна начнётся только после завершения обеих
     * областей разрушения.
     */
    public static void requestBedrock(ServerLevel level) {

        ApocalypseSession session =
                SESSIONS.get(level.dimension());

        if (session == null) {

            OneBlockPlus.LOGGER.warn(
                    "Bedrock spread request ignored: apocalypse sequence is not prepared."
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
     * Запоминает запрос на распространение скалка.
     *
     * Скалк не начнёт распространяться раньше бедрока.
     */
    public static void requestSculk(ServerLevel level) {

        ApocalypseSession session =
                SESSIONS.get(level.dimension());

        if (session == null) {

            OneBlockPlus.LOGGER.warn(
                    "Sculk spread request ignored: apocalypse sequence is not prepared."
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

                case WAIT_DESTRUCTION -> {
                    // Ожидаем повторного удара бедрока.
                }

                case SHATTERING ->
                        tickShattering(session);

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
     * Ждёт завершения внешнего и центрального разрушения.
     */
    private static void tickShattering(
            ApocalypseSession session
    ) {

        boolean outerRunning =
                CinematicWideWorldShatterManager.isRunning(
                        session.level
                );

        boolean centralRunning =
                CinematicWorldShatterManager.isRunning(
                        session.level
                );

        if (outerRunning || centralRunning) {
            return;
        }

        OneBlockPlus.LOGGER.info(
                "Outer and central world destruction completed."
        );

        if (session.bedrockRequested) {

            startBedrockWave(session);

        } else {

            session.stage =
                    Stage.WAIT_BEDROCK;
        }
    }

    private static void tickWaitBedrock(
            ApocalypseSession session
    ) {

        if (session.bedrockRequested) {
            startBedrockWave(session);
        }
    }

    private static void startBedrockWave(
            ApocalypseSession session
    ) {

        if (session.stage == Stage.BEDROCK_SPREAD
                || session.stage == Stage.WAIT_SCULK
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

    private static void tickWaitSculk(
            ApocalypseSession session
    ) {

        if (session.sculkRequested) {
            startSculkWave(session);
        }
    }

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

    public static void stop(ServerLevel level) {

        ApocalypseSession session =
                SESSIONS.remove(level.dimension());

        if (session == null) {
            return;
        }

        stopSession(session);
    }

    public static void stopBedrock(ServerLevel level) {

        CinematicWideWorldCorruptionManager.stopBedrock(
                level
        );
    }

    public static void stopSculk(ServerLevel level) {

        CinematicWideWorldCorruptionManager.stopSculk(
                level
        );
    }
}