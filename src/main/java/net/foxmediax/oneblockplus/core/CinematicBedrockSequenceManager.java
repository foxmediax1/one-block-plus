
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

public final class CinematicBedrockSequenceManager {

    /*
     * Падение бедрокового массива длится 100 тиков.
     *
     * Дополнительные 2 тика — страховка,
     * чтобы заражение началось после фактического удара.
     */
    private static final int FALL_TICKS = 100;

    private static final int IMPACT_SAFETY_TICKS = 2;

    private static final int INFECTION_DELAY_TICKS =
            FALL_TICKS + IMPACT_SAFETY_TICKS;

    private static final Map<
            ResourceKey<Level>,
            SequenceSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicBedrockSequenceManager() {
    }

    private enum Stage {

        /*
         * Эндермены вращаются и сходятся к центру.
         */
        ENDERMAN_CONVERGENCE,

        /*
         * Бедроковая сфера падает к поверхности.
         */
        BEDROCK_FALL
    }

    private static final class SequenceSession {

        private final ServerLevel level;

        private Stage stage =
                Stage.ENDERMAN_CONVERGENCE;

        private int elapsedTicks;

        private boolean infectionStarted;

        private SequenceSession(
                ServerLevel level
        ) {

            this.level = level;
        }
    }

    /**
     * Запускает последовательность схождения эндерменов
     * и появления бедрокового массива.
     */
    public static void start(
            ServerLevel level
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "Bedrock sequence cancelled: wrong dimension."
            );

            return;
        }

        register();

        /*
         * Удаляем предыдущую последовательность,
         * если она осталась от старого запуска.
         *
         * Метеоритный дождь пока продолжается.
         */
        SESSIONS.remove(
                level.dimension()
        );

        CinematicBedrockClusterManager.stop(level);

        CinematicBedrockInfectionManager.stop(level);

        CinematicEndermanOrbitManager.stop(level);

        CinematicAAAParticlesManager.stop(level);

        /*
         * Система AAA Particles начинает отслеживать
         * появление будущего бедрокового скопления.
         */
        CinematicAAAParticlesManager.start(level);

        /*
         * Сначала запускаем эндерменов.
         *
         * Бедроковая сфера пока не создаётся.
         */
        CinematicEndermanOrbitManager.start(level);

        SESSIONS.put(
                level.dimension(),
                new SequenceSession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Bedrock sequence started. Waiting for Enderman convergence."
        );
    }

    private static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicBedrockSequenceManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock sequence manager registered."
        );
    }

    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                SequenceSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            SequenceSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                stopSession(session);

                iterator.remove();

                continue;
            }

            switch (session.stage) {

                case ENDERMAN_CONVERGENCE ->
                        tickEndermanConvergence(session);

                case BEDROCK_FALL ->
                        tickBedrockFall(session);
            }
        }
    }

    /**
     * Дожидается завершения орбиты и схождения эндерменов.
     *
     * Только после получения сигнала создаётся бедрок.
     */
    private static void tickEndermanConvergence(
            SequenceSession session
    ) {

        ServerLevel level =
                session.level;

        if (!CinematicEndermanOrbitManager
                .consumeConvergenceComplete(level)) {

            return;
        }

        /*
         * CinematicBedrockClusterManager.start()
         * вызывает EndermanOrbitManager.start().
         *
         * Пропускаем этот повторный запуск,
         * поскольку схождение уже завершено.
         */
        CinematicEndermanOrbitManager.skipNextStart(level);

        /*
         * Теперь создаём основную бедроковую сферу.
         *
         * Внутри этого метода также запускается
         * система небольших падающих бедроковых групп.
         */
        CinematicBedrockClusterManager.start(level);

        session.stage =
                Stage.BEDROCK_FALL;

        session.elapsedTicks = 0;

        OneBlockPlus.LOGGER.info(
                "Enderman convergence completed. Bedrock cluster spawned."
        );
    }

    /**
     * Ожидает фактического завершения падения бедрока.
     */
    private static void tickBedrockFall(
            SequenceSession session
    ) {

        if (session.infectionStarted) {
            return;
        }

        session.elapsedTicks++;

        if (session.elapsedTicks < INFECTION_DELAY_TICKS) {
            return;
        }

        session.infectionStarted = true;

        /*
         * Метеориты прекращаются только после того,
         * как бедроковый массив достиг поверхности.
         */
        CinematicMeteorWaveManager.stop(
                session.level
        );

        /*
         * После удара запускаем заражение мира.
         */
        CinematicBedrockInfectionManager.start(
                session.level
        );

        OneBlockPlus.LOGGER.info(
                "Bedrock impact completed. Infection started."
        );
    }

    /**
     * Очистка всех систем последовательности.
     */
    private static void stopSession(
            SequenceSession session
    ) {

        ServerLevel level =
                session.level;

        CinematicMeteorWaveManager.stop(level);

        CinematicBedrockInfectionManager.stop(level);

        CinematicBedrockClusterManager.stop(level);

        CinematicBedrockSkyfallManager.stop(level);

        CinematicEndermanOrbitManager.stop(level);

        CinematicAAAParticlesManager.stop(level);

        OneBlockPlus.LOGGER.info(
                "Cinematic bedrock sequence stopped."
        );
    }

    /**
     * Останавливает последовательность вручную.
     */
    public static void stop(
            ServerLevel level
    ) {

        SequenceSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session != null) {

            stopSession(session);

        } else {

            CinematicMeteorWaveManager.stop(level);

            CinematicBedrockInfectionManager.stop(level);

            CinematicBedrockClusterManager.stop(level);

            CinematicBedrockSkyfallManager.stop(level);

            CinematicEndermanOrbitManager.stop(level);

            CinematicAAAParticlesManager.stop(level);
        }
    }
}
