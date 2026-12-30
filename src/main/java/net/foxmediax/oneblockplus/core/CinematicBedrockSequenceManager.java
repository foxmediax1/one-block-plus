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
         * Сначала появляются только эндермены.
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
             * Ждём полного схождения эндерменов.
             */
            if (!session.clusterSpawned) {

                if (!CinematicEndermanOrbitManager
                        .consumeConvergenceComplete(level)) {

                    continue;
                }

                /*
                 * Предотвращаем повторный запуск орбиты
                 * из BedrockClusterManager.start().
                 */
                CinematicEndermanOrbitManager.skipNextStart(level);

                CinematicBedrockClusterManager.start(level);

                session.clusterSpawned = true;
                session.clusterAge = 0;

                OneBlockPlus.LOGGER.info(
                        "All Endermen converged. Bedrock cluster created."
                );

                continue;
            }

            /*
             * Считаем время после создания скопления.
             */
            session.clusterAge++;

            /*
             * На 100-м тике сфера касается земли.
             * В тот же игровой тик запускается тряска камеры.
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

    public static void stop(ServerLevel level) {

        SequenceSession session =
                SESSIONS.remove(level.dimension());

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