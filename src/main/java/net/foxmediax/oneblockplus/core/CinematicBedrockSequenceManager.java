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

    private static final int FIRST_IMPACT_TICK = 100;

    private static final int SESSION_FINISH_TICK = 104;

    private static final Map<
            ResourceKey<Level>,
            SequenceSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicBedrockSequenceManager() {
    }

    private static final class SequenceSession {

        private final ServerLevel level;

        private boolean clusterSpawned;

        private int clusterAge;

        private SequenceSession(ServerLevel level) {
            this.level = level;
        }
    }

    /**
     * Запускает последовательность:
     *
     * 1. Эндермены начинают вращаться.
     * 2. Эндермены постепенно ускоряются.
     * 3. Эндермены сходятся в одну точку.
     * 4. После полного схождения создаётся бедроковое скопление.
     * 5. Скопление падает на землю.
     */
    public static void start(ServerLevel level) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            return;
        }

        register();

        stop(level);

        CinematicBedrockInfectionManager.stop(level);

        CinematicAAAParticlesManager.start(level);

        /*
         * Сначала запускаем только вращение эндерменов.
         *
         * Бедроковое скопление на этой стадии
         * ещё не создаётся.
         */
        CinematicEndermanOrbitManager.start(level);

        /*
         * Регистрируем последовательность.
         * Она будет ожидать сигнал о завершении схождения.
         */
        SESSIONS.put(
                level.dimension(),
                new SequenceSession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Bedrock sequence started. Waiting for Endermen convergence."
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

    private static void tick(MinecraftServer server) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                SequenceSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            SequenceSession session =
                    iterator.next().getValue();

            ServerLevel level =
                    session.level;

            if (level.players().isEmpty()) {

                stopSession(session);

                iterator.remove();

                continue;
            }

            /*
             * Первая стадия:
             * ожидаем полного схождения эндерменов.
             */
            if (!session.clusterSpawned) {

                if (!CinematicEndermanOrbitManager
                        .consumeConvergenceComplete(level)) {

                    continue;
                }

                /*
                 * Только теперь создаём бедроковое скопление.
                 * Оно сразу начинает собственную анимацию падения.
                 */
                CinematicBedrockClusterManager.start(level);

                session.clusterSpawned = true;

                session.clusterAge = 0;

                OneBlockPlus.LOGGER.info(
                        "Endermen convergence completed. Bedrock cluster spawned."
                );

                continue;
            }

            /*
             * Время после появления бедрокового скопления.
             */
            session.clusterAge++;

            /*
             * На 100-м тике скопление должно достигнуть земли.
             * Запускаем тряску камеры.
             */
            if (session.clusterAge == FIRST_IMPACT_TICK) {

                CinematicCameraShakeState.trigger(
                        28,
                        0.68F
                );

                OneBlockPlus.LOGGER.info(
                        "First bedrock ground impact camera shake triggered."
                );
            }

            /*
             * Последовательность завершена.
             * Само скопление продолжает управляться
             * CinematicBedrockClusterManager.
             */
            if (session.clusterAge >= SESSION_FINISH_TICK) {

                iterator.remove();
            }
        }
    }

    private static void stopSession(
            SequenceSession session
    ) {

        ServerLevel level =
                session.level;

        CinematicBedrockClusterManager.stop(level);

        CinematicBedrockSkyfallManager.stop(level);

        CinematicEndermanOrbitManager.stop(level);

        CinematicBedrockInfectionManager.stop(level);

        CinematicAAAParticlesManager.stop(level);
    }

    /**
     * Останавливает последовательность и все связанные с ней эффекты.
     */
    public static void stop(ServerLevel level) {

        SequenceSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        if (session != null) {

            stopSession(session);

        } else {

            CinematicBedrockClusterManager.stop(level);

            CinematicBedrockSkyfallManager.stop(level);

            CinematicEndermanOrbitManager.stop(level);

            CinematicAAAParticlesManager.stop(level);
        }
    }
}