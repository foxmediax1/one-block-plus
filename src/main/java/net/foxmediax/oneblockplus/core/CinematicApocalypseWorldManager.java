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

    private static volatile boolean shattering;

    private static volatile boolean voidReady;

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

        private boolean villageSurfaceCleanupStarted;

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

        CinematicBedrockBeaconManager.clear(level);

        CinematicWorldSurfaceCache.begin(level);

        ApocalypseSession session =
                new ApocalypseSession(level);

        SESSIONS.put(
                dimension,
                session
        );

        shattering = false;

        voidReady = false;

        CinematicApocalypsePulseManager.start(level);

        OneBlockPlus.LOGGER.info(
                "Apocalypse sequence prepared. Waiting for bedrock impact."
        );
    }

    /**
     * Вызывается после завершения повторного удара бедрока.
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

        CinematicWideWorldCorruptionManager.startBedrock(
                level
        );

        OneBlockPlus.LOGGER.info(
                "Bedrock impact confirmed. Global bedrock infection started."
        );
    }

    /**
     * Совместимость со старым вызовом HUD.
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
     * Скалк в этой последовательности не используется.
     */
    public static void requestSculk(ServerLevel level) {

        OneBlockPlus.LOGGER.info(
                "Sculk spread skipped: the cinematic world is being consumed by bedrock."
        );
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
                    // Ожидаем повторного удара бедрокового массива.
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
     * Дожидается окончания заражения и превращает
     * основное бедроковое скопление в маяк.
     */
    private static void tickBedrockSpread(
            ApocalypseSession session
    ) {

        ServerLevel level =
                session.level;

        if (CinematicWideWorldCorruptionManager.isBedrockRunning(level)) {
            return;
        }

        OneBlockPlus.LOGGER.info(
                "Bedrock infection completed. Transforming the cluster into a beacon structure."
        );

        CinematicBedrockBeaconManager.transform(level);

        CinematicBedrockSkyfallManager.stop(level);

        CinematicEndermanOrbitManager.stop(level);

        session.stage =
                Stage.SHATTERING;

        /*
         * Сначала запускаем общее расщепление мира.
         */
        CinematicFastWorldShatterManager.start(level);

        /*
         * Внешняя область разрушается параллельно:
         * она покрывает всю высоту мира по осям X, Y и Z.
         */
        CinematicWideWorldShatterManager.start(level);

        shattering = true;

        OneBlockPlus.LOGGER.info(
                "Beacon transformation completed. Fast world shattering started."
        );
    }

    /**
     * Ждёт завершения общего разрушения и дополнительной
     * очистки поверхности деревни.
     */
    private static boolean tickShattering(
            ApocalypseSession session
    ) {

        ServerLevel level =
                session.level;

        /*
         * Не запускаем следующую стадию,
         * пока общий менеджер не закончит работу.
         */
        if (CinematicFastWorldShatterManager.isRunning(level)) {
            return false;
        }

        if (CinematicWideWorldShatterManager.isRunning(level)) {
            return false;
        }

        /*
         * После общего расщепления отдельно проверяем площадку,
         * на которой была построена деревня.
         */
        if (!session.villageSurfaceCleanupStarted) {

            session.villageSurfaceCleanupStarted = true;

            CinematicVillageSurfaceCleanupManager.start(level);

            OneBlockPlus.LOGGER.info(
                    "General shattering completed. Starting final village foundation cleanup."
            );

            return false;
        }

        if (CinematicVillageSurfaceCleanupManager.isRunning(level)) {
            return false;
        }

        CinematicApocalypsePulseManager.stop(level);

        CinematicWorldSurfaceCache.clear(level);

        shattering = false;

        voidReady = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic world and village foundation completely cleared. The camera can descend into the void."
        );

        return true;
    }

    /**
     * Проверяет, должна ли камера ждать завершения разрушения.
     */
    public static boolean mustWaitForWorldClear(
            ServerLevel level
    ) {

        ApocalypseSession session =
                SESSIONS.get(level.dimension());

        return session != null
                && session.stage != Stage.WAIT_DESTRUCTION;
    }

    /**
     * Очистка при досрочном прерывании кат-сцены.
     */
    private static void stopSession(
            ApocalypseSession session
    ) {

        ServerLevel level =
                session.level;

        CinematicVillageSurfaceCleanupManager.stop(level);

        CinematicFastWorldShatterManager.stop(level);

        CinematicWideWorldShatterManager.stop(level);

        CinematicWorldShatterManager.stop(level);

        CinematicVoidFloorManager.stop(level);

        CinematicWideWorldCorruptionManager.stopBedrock(level);

        CinematicWideWorldCorruptionManager.stopSculk(level);

        CinematicBedrockSkyfallManager.stop(level);

        CinematicEndermanOrbitManager.stop(level);

        CinematicApocalypsePulseManager.stop(level);

        CinematicBedrockClusterManager.stop(level);

        CinematicBedrockBeaconManager.clear(level);

        CinematicWorldSurfaceCache.clear(level);

        shattering = false;

        voidReady = false;

        OneBlockPlus.LOGGER.info(
                "Apocalypse sequence stopped."
        );
    }

    public static void stop(ServerLevel level) {

        ApocalypseSession session =
                SESSIONS.get(level.dimension());

        /*
         * Нельзя отменять очистку, пока бедрок распространяется
         * или пока выполняется расщепление поверхности.
         *
         * Завершение будет отложено до полной очистки деревни.
         */
        if (session != null
                && session.stage != Stage.WAIT_DESTRUCTION) {

            OneBlockPlus.LOGGER.info(
                    "Apocalypse stop deferred: waiting for world destruction to finish."
            );

            return;
        }

        session =
                SESSIONS.remove(level.dimension());

        if (session != null) {

            stopSession(session);

        } else {

            CinematicVillageSurfaceCleanupManager.stop(level);

            CinematicFastWorldShatterManager.stop(level);

            CinematicWideWorldShatterManager.stop(level);

            CinematicWorldShatterManager.stop(level);

            CinematicVoidFloorManager.stop(level);

            CinematicWideWorldCorruptionManager.stopBedrock(level);

            CinematicWideWorldCorruptionManager.stopSculk(level);

            CinematicBedrockSkyfallManager.stop(level);

            CinematicEndermanOrbitManager.stop(level);

            CinematicApocalypsePulseManager.stop(level);

            CinematicWorldSurfaceCache.clear(level);

            shattering = false;

            voidReady = false;
        }
    }

    public static void stopBedrock(ServerLevel level) {

        CinematicWideWorldCorruptionManager.stopBedrock(level);
    }

    public static void stopSculk(ServerLevel level) {

        CinematicWideWorldCorruptionManager.stopSculk(level);
    }

    public static boolean isShattering() {
        return shattering;
    }

    public static boolean isVoidReady() {
        return voidReady;
    }
}