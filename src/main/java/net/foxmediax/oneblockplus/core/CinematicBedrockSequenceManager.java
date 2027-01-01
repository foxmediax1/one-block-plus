package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import net.minecraft.world.level.Level;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

public final class CinematicBedrockSequenceManager {

    private static final int FIRST_IMPACT_TICK = 100;

    private static final int SESSION_FINISH_TICK = 104;

    private static final Map<
            ResourceKey<Level>,
            SequenceSession
            > SESSIONS = new HashMap<>();

    /*
     * Измерения, в которых скопление уже создано,
     * но пока удерживается в воздухе.
     */
    private static final Set<
            ResourceKey<Level>
            > HOLDING_CLUSTERS = new HashSet<>();

    private static boolean registered;

    private CinematicBedrockSequenceManager() {
    }

    private static final class SequenceSession {

        private final ServerLevel level;

        private boolean clusterReleased;

        private int clusterAge;

        private SequenceSession(ServerLevel level) {
            this.level = level;
        }
    }

    /**
     * Запускает вращение эндерменов и одновременно
     * создаёт неподвижное бедроковое скопление.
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
         * Сначала запускаем орбиту эндерменов.
         */
        CinematicEndermanOrbitManager.start(level);

        /*
         * Бедроковое скопление создаётся уже сейчас,
         * но пока не должно падать.
         */
        HOLDING_CLUSTERS.add(
                level.dimension()
        );

        /*
         * BedrockClusterManager.start() вызывает
         * EndermanOrbitManager.start() повторно.
         *
         * Пропускаем именно этот повторный вызов.
         */
        CinematicEndermanOrbitManager.skipNextStart(level);

        CinematicBedrockClusterManager.start(level);

        SESSIONS.put(
                level.dimension(),
                new SequenceSession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Bedrock sequence started. Endermen orbit and the bedrock cluster is held in the sky."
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
             * ждём завершения схождения эндерменов.
             */
            if (!session.clusterReleased) {

                if (!CinematicEndermanOrbitManager
                        .consumeConvergenceComplete(level)) {

                    continue;
                }

                /*
                 * Теперь разрешаем бедроковому шару падать.
                 */
                HOLDING_CLUSTERS.remove(
                        level.dimension()
                );

                session.clusterReleased = true;

                session.clusterAge = 0;

                OneBlockPlus.LOGGER.info(
                        "Endermen convergence completed. Bedrock cluster released."
                );

                continue;
            }

            /*
             * Время после начала падения скопления.
             */
            session.clusterAge++;

            /*
             * На 100-м тике сфера касается земли.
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

            if (session.clusterAge >= SESSION_FINISH_TICK) {

                iterator.remove();
            }
        }
    }

    /**
     * Сообщает контроллеру скопления,
     * что падение ещё нельзя начинать.
     */
    public static boolean isHoldingCluster(
            ServerLevel level
    ) {

        return HOLDING_CLUSTERS.contains(
                level.dimension()
        );
    }

    private static void stopSession(
            SequenceSession session
    ) {

        ServerLevel level =
                session.level;

        HOLDING_CLUSTERS.remove(
                level.dimension()
        );

        CinematicBedrockClusterManager.stop(level);

        CinematicBedrockSkyfallManager.stop(level);

        CinematicEndermanOrbitManager.stop(level);

        CinematicBedrockInfectionManager.stop(level);

        CinematicAAAParticlesManager.stop(level);
    }

    public static void stop(ServerLevel level) {

        HOLDING_CLUSTERS.remove(
                level.dimension()
        );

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