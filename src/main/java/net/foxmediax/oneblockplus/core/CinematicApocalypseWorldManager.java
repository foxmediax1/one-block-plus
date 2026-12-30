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

    private static final int BEACON_REVEAL_TICKS = 60;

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

        BEACON_REVEAL,

        SHATTERING
    }

    private static final class ApocalypseSession {

        private final ServerLevel level;

        private Stage stage =
                Stage.WAIT_DESTRUCTION;

        private int stageTicks;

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

        voidReady = false;

        /*
         * Ждём появления основного скопления,
         * формируем его сферу и запускаем небесные эффекты.
         */
        CinematicBedrockSkyEffectsManager.start(level);

        OneBlockPlus.LOGGER.info(
                "Apocalypse sequence prepared. Waiting for bedrock impact."
        );
    }

    /**
     * Начинается после второго удара основного скопления.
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
         * Эндермены переходят к постоянным
         * телепортациям над деревней.
         */
        CinematicEndermanOrbitManager.start(level);

        CinematicWideWorldCorruptionManager.startBedrock(
                level
        );

        OneBlockPlus.LOGGER.info(
                "Bedrock impact confirmed. Global bedrock infection started."
        );
    }

    /**
     * Оставлено для совместимости с HUD.
     */
    public static void requestBedrock(ServerLevel level) {

        if (!SESSIONS.containsKey(level.dimension())) {
            return;
        }

        OneBlockPlus.LOGGER.info(
                "Bedrock infection request received. The impact-driven wave is already active."
        );
    }

    public static void requestSculk(ServerLevel level) {

        OneBlockPlus.LOGGER.info(
                "Sculk spread skipped: the cinematic world is being consumed by bedrock."
        );
    }

    private static void tick(
            MinecraftServer server
    ) {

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
                    // Ожидаем второй удар.
                }

                case BEDROCK_SPREAD ->
                        tickBedrockSpread(session);

                case BEACON_REVEAL ->
                        tickBeaconReveal(session);

                case SHATTERING -> {

                    if (tickShattering(session)) {
                        iterator.remove();
                    }
                }
            }
        }
    }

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

        /*
         * Завершаем падения малых скоплений
         * и небесные молнии.
         */
        CinematicBedrockSkyEffectsManager.stop(level);

        /*
         * Удаляем визуальное скопление и создаём
         * настоящую структуру с маяком.
         */
        CinematicBedrockBeaconManager.transform(level);

        session.stage =
                Stage.BEACON_REVEAL;

        session.stageTicks = 0;

        OneBlockPlus.LOGGER.info(
                "Bedrock infection completed. Beacon structure created."
        );
    }

    /**
     * Даём зрителю время увидеть маяк до очистки чанков.
     */
    private static void tickBeaconReveal(
            ApocalypseSession session
    ) {

        session.stageTicks++;

        if (session.stageTicks < BEACON_REVEAL_TICKS) {
            return;
        }

        session.stage =
                Stage.SHATTERING;

        CinematicFastWorldShatterManager.start(
                session.level
        );

        OneBlockPlus.LOGGER.info(
                "Beacon reveal completed. Fast world shattering started."
        );
    }

    private static boolean tickShattering(
            ApocalypseSession session
    ) {

        ServerLevel level =
                session.level;

        if (CinematicFastWorldShatterManager.isRunning(level)) {
            return false;
        }

        CinematicEndermanOrbitManager.stop(level);

        CinematicWorldSurfaceCache.clear(level);

        voidReady = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic world completely cleared. The camera can descend into the void."
        );

        return true;
    }

    private static void stopSession(
            ApocalypseSession session
    ) {

        ServerLevel level =
                session.level;

        CinematicFastWorldShatterManager.stop(level);

        CinematicWideWorldShatterManager.stop(level);

        CinematicWorldShatterManager.stop(level);

        CinematicVoidFloorManager.stop(level);

        CinematicWideWorldCorruptionManager.stopBedrock(level);

        CinematicWideWorldCorruptionManager.stopSculk(level);

        CinematicBedrockSkyEffectsManager.stop(level);

        CinematicEndermanOrbitManager.stop(level);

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

            CinematicFastWorldShatterManager.stop(level);

            CinematicWideWorldShatterManager.stop(level);

            CinematicWorldShatterManager.stop(level);

            CinematicVoidFloorManager.stop(level);

            CinematicWideWorldCorruptionManager.stopBedrock(level);

            CinematicWideWorldCorruptionManager.stopSculk(level);

            CinematicBedrockSkyEffectsManager.stop(level);

            CinematicEndermanOrbitManager.stop(level);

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

    public static boolean isVoidReady() {
        return voidReady;
    }
}