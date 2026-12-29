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

public final class CinematicApocalypseWorldManager {

    private static final Map<
            ResourceKey<Level>,
            ApocalypseSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private static boolean voidReady;

    private CinematicApocalypseWorldManager() {
    }

    private enum Stage {

        WAIT_DESTRUCTION,

        BEDROCK_SPREAD,

        SHATTERING
    }

    private static final class ApocalypseSession {

        private final ServerLevel level;

        private Stage stage =
                Stage.WAIT_DESTRUCTION;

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
     * Здесь ещё не начинается ни заражение,
     * ни разрушение мира.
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
         * Удаляем маяк от предыдущей кат-сцены,
         * если он сохранился в измерении.
         */
        CinematicBedrockBeaconManager.clear(level);

        /*
         * Сохраняем исходные высоты до заражения.
         */
        CinematicWorldSurfaceCache.begin(level);

        ApocalypseSession session =
                new ApocalypseSession(level);

        SESSIONS.put(
                dimension,
                session
        );

        voidReady = false;

        OneBlockPlus.LOGGER.info(
                "Apocalypse sequence prepared. Waiting for bedrock impact."
        );
    }

    /**
     * Вызывается после завершения повторного удара
     * бедрокового скопления.
     *
     * Именно здесь начинается заражение мира.
     */
    public static void beginDestruction(ServerLevel level) {

        ApocalypseSession session =
                SESSIONS.get(level.dimension());

        if (session == null) {

            OneBlockPlus.LOGGER.warn(
                    "Bedrock impact ignored: apocalypse sequence is not prepared."
            );

            return;
        }

        if (session.stage != Stage.WAIT_DESTRUCTION) {
            return;
        }

        session.stage =
                Stage.BEDROCK_SPREAD;

        /*
         * Сначала распространяется бедрок.
         * Разрушение мира пока запрещено.
         */
        CinematicWideWorldCorruptionManager.startBedrock(
                level
        );

        OneBlockPlus.LOGGER.info(
                "Bedrock impact confirmed. Global bedrock infection started."
        );
    }

    /**
     * Совместимость со старым вызовом HUD.
     *
     * Теперь заражение уже запускается непосредственно
     * событием удара бедрокового скопления.
     */
    public static void requestBedrock(ServerLevel level) {

        ApocalypseSession session =
                SESSIONS.get(level.dimension());

        if (session == null) {
            return;
        }

        OneBlockPlus.LOGGER.info(
                "Bedrock infection request received. The impact-driven wave is already active."
        );
    }

    /**
     * Распространение скалка в новой последовательности
     * не используется.
     *
     * Сохраняем метод, поскольку HUD обращается к нему.
     */
    public static void requestSculk(ServerLevel level) {

        OneBlockPlus.LOGGER.info(
                "Sculk spread skipped: the cinematic world is being consumed by bedrock."
        );
    }

    /**
     * Главный серверный цикл.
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

                case WAIT_DESTRUCTION -> {
                    // Ожидаем завершения повторного удара.
                }

                case BEDROCK_SPREAD ->
                        tickBedrockSpread(session);

                case SHATTERING -> {

                    if (tickShattering(session)) {
                        iterator.remove();
                    }
                }
            }
        }
    }

    /**
     * Ожидает полного завершения бедроковой волны.
     */
    private static void tickBedrockSpread(
            ApocalypseSession session
    ) {

        if (CinematicWideWorldCorruptionManager.isBedrockRunning(
                session.level
        )) {
            return;
        }

        ServerLevel level =
                session.level;

        OneBlockPlus.LOGGER.info(
                "Bedrock infection completed. Transforming the cluster into a beacon structure."
        );

        /*
         * Убираем визуальное скопление и создаём
         * настоящую структуру с активируемым маяком.
         */
        CinematicBedrockBeaconManager.transform(level);

        /*
         * Только теперь начинается исчезновение мира.
         */
        session.stage =
                Stage.SHATTERING;

        /*
         * Внешняя область 64 x 64 чанка.
         */
        CinematicWideWorldShatterManager.start(level);

        /*
         * Центральная область с деревней.
         */
        CinematicWorldShatterManager.start(level);

        /*
         * Удаляем нижний слой бедрока,
         * чтобы камера могла оказаться в настоящей пустоте.
         */
        CinematicVoidFloorManager.start(level);

        OneBlockPlus.LOGGER.info(
                "Beacon transformation completed. World shattering and void preparation started."
        );
    }

    /**
     * Ждёт полного исчезновения загруженных чанков
     * и очистки нижнего слоя.
     */
    private static boolean tickShattering(
            ApocalypseSession session
    ) {

        ServerLevel level =
                session.level;

        boolean outerRunning =
                CinematicWideWorldShatterManager.isRunning(
                        level
                );

        boolean centralRunning =
                CinematicWorldShatterManager.isRunning(
                        level
                );

        boolean voidFloorRunning =
                CinematicVoidFloorManager.isRunning(
                        level
                );

        if (outerRunning
                || centralRunning
                || voidFloorRunning) {

            return false;
        }

        CinematicWorldSurfaceCache.clear(level);

        voidReady = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic world completely cleared. The camera can descend into the void."
        );

        return true;
    }

    /**
     * Очистка при прерывании кат-сцены.
     */
    private static void stopSession(
            ApocalypseSession session
    ) {

        ServerLevel level =
                session.level;

        CinematicWideWorldShatterManager.stop(level);

        CinematicWorldShatterManager.stop(level);

        CinematicVoidFloorManager.stop(level);

        CinematicWideWorldCorruptionManager.stopBedrock(level);

        CinematicWideWorldCorruptionManager.stopSculk(level);

        CinematicBedrockClusterManager.stop(level);

        CinematicBedrockBeaconManager.clear(level);

        CinematicWorldSurfaceCache.clear(level);

        voidReady = false;

        OneBlockPlus.LOGGER.info(
                "Apocalypse sequence stopped."
        );
    }

    public static void stop(ServerLevel level) {

        ApocalypseSession session =
                SESSIONS.remove(level.dimension());

        if (session != null) {

            stopSession(session);

        } else {

            /*
             * Даже если основная последовательность уже
             * завершилась, аварийно останавливаем оставшиеся
             * операции, если они ещё существуют.
             */
            CinematicWideWorldShatterManager.stop(level);

            CinematicWorldShatterManager.stop(level);

            CinematicVoidFloorManager.stop(level);

            CinematicWideWorldCorruptionManager.stopBedrock(level);

            CinematicWideWorldCorruptionManager.stopSculk(level);

            CinematicWorldSurfaceCache.clear(level);
        }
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

    /**
     * Показывает, завершена ли подготовка пустоты.
     */
    public static boolean isVoidReady() {
        return voidReady;
    }
}