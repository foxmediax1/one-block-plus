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
     * Добавляем ещё 2 серверных тика как страховку,
     * чтобы заражение началось после фактического удара.
     *
     * В CinematicBedrockClusterManager должно быть:
     * FALL_TICKS = 100.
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

    private static final class SequenceSession {

        private final ServerLevel level;

        private int elapsedTicks;

        private boolean infectionStarted;

        private SequenceSession(
                ServerLevel level
        ) {

            this.level = level;
        }
    }

    /**
     * Запускает падение бедрокового массива.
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
         * Удаляем только старую последовательность.
         * Метеоритный дождь пока должен продолжаться.
         */
        SESSIONS.remove(
                level.dimension()
        );

        CinematicBedrockClusterManager.stop(level);

        CinematicBedrockInfectionManager.stop(level);

        CinematicBedrockClusterManager.start(level);

        SESSIONS.put(
                level.dimension(),
                new SequenceSession(level)
        );

        OneBlockPlus.LOGGER.info(
                "Bedrock sequence started. Infection will begin after {} server ticks.",
                INFECTION_DELAY_TICKS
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

    /**
     * Ожидает фактического завершения падения по серверным тикам.
     */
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

                CinematicMeteorWaveManager.stop(
                        session.level
                );

                CinematicBedrockInfectionManager.stop(
                        session.level
                );

                CinematicBedrockClusterManager.stop(
                        session.level
                );

                iterator.remove();

                continue;
            }

            if (session.infectionStarted) {
                continue;
            }

            session.elapsedTicks++;

            if (session.elapsedTicks < INFECTION_DELAY_TICKS) {
                continue;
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
             * Теперь запускаем заражение.
             */
            CinematicBedrockInfectionManager.start(
                    session.level
            );

            OneBlockPlus.LOGGER.info(
                    "Bedrock impact completed. Infection started."
            );
        }
    }

    /**
     * Останавливает последовательность и все её эффекты.
     */
    public static void stop(
            ServerLevel level
    ) {

        SequenceSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        CinematicMeteorWaveManager.stop(level);

        CinematicBedrockInfectionManager.stop(level);

        CinematicBedrockClusterManager.stop(level);

        if (session != null) {

            OneBlockPlus.LOGGER.info(
                    "Cinematic bedrock sequence stopped."
            );
        }
    }
}