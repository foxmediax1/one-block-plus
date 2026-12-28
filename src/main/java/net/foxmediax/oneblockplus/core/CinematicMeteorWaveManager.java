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

public final class CinematicMeteorWaveManager {

    /*
     * Интервал между началами метеоритных волн.
     *
     * Последняя ракета предыдущей волны завершается
     * приблизительно за 107 тиков.
     */
    private static final int WAVE_INTERVAL_TICKS = 115;

    private static final Map<
            ResourceKey<Level>,
            WaveSession
            > SESSIONS = new HashMap<>();

    private static boolean registered;

    private CinematicMeteorWaveManager() {
    }

    private static final class WaveSession {

        private final ServerLevel level;

        private int elapsedTicks;

        private WaveSession(
                ServerLevel level
        ) {

            this.level = level;
        }
    }

    /**
     * Запускает непрерывный метеоритный дождь.
     *
     * Первая волна запускается немедленно.
     * Следующие запускаются автоматически.
     */
    public static void start(
            ServerLevel level
    ) {

        if (!level.dimension().equals(
                CinematicDimensionManager.DIMENSION_KEY
        )) {

            OneBlockPlus.LOGGER.warn(
                    "Meteor wave manager cancelled: wrong dimension."
            );

            return;
        }

        register();

        /*
         * Останавливаем старую сессию этого измерения,
         * если предыдущая кат-сцена была прервана.
         */
        stop(level);

        SESSIONS.put(
                level.dimension(),
                new WaveSession(level)
        );

        /*
         * Первая волна запускается сразу.
         */
        CinematicMeteorManager.start(level);

        OneBlockPlus.LOGGER.info(
                "Continuous cinematic meteor shower started."
        );
    }

    /**
     * Регистрирует серверный обработчик один раз.
     */
    private static void register() {

        if (registered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                CinematicMeteorWaveManager::tick
        );

        registered = true;

        OneBlockPlus.LOGGER.info(
                "Cinematic meteor wave manager registered."
        );
    }

    /**
     * Серверный цикл повторных волн.
     */
    private static void tick(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<
                ResourceKey<Level>,
                WaveSession
                >> iterator =
                SESSIONS.entrySet().iterator();

        while (iterator.hasNext()) {

            WaveSession session =
                    iterator.next().getValue();

            if (session.level.players().isEmpty()) {

                CinematicMeteorManager.stop(
                        session.level
                );

                iterator.remove();

                continue;
            }

            session.elapsedTicks++;

            if (session.elapsedTicks < WAVE_INTERVAL_TICKS) {
                continue;
            }

            session.elapsedTicks = 0;

            /*
             * MeteorManager сам проверяет,
             * не осталась ли активной предыдущая волна.
             */
            CinematicMeteorManager.start(
                    session.level
            );
        }
    }

    /**
     * Останавливает повторный запуск волн
     * и все текущие метеориты.
     */
    public static void stop(
            ServerLevel level
    ) {

        WaveSession session =
                SESSIONS.remove(
                        level.dimension()
                );

        CinematicMeteorManager.stop(level);

        if (session != null) {

            OneBlockPlus.LOGGER.info(
                    "Continuous cinematic meteor shower stopped."
            );
        }
    }
}