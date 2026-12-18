
package net.foxmediax.oneblockplus.core;

import net.foxmediax.oneblockplus.OneBlockPlus;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class OneBlockTickManager {

    private static final List<TickHandler> HANDLERS =
            new ArrayList<>();

    private static boolean registered;

    private OneBlockTickManager() {
    }

    /**
     * Регистрирует основной серверный обработчик.
     * Вызывать один раз при инициализации мода.
     */
    public static void register() {

        if (registered) {
            return;
        }

        registered = true;

        ServerTickEvents.END_SERVER_TICK.register(
                OneBlockTickManager::onEndServerTick
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ server tick manager initialized."
        );
    }

    /**
     * Регистрирует отдельную игровую систему.
     * Например, менеджер бесконечного блока или фаз.
     */
    public static void registerHandler(TickHandler handler) {

        Objects.requireNonNull(handler, "handler");

        if (HANDLERS.contains(handler)) {
            return;
        }

        HANDLERS.add(handler);

        OneBlockPlus.LOGGER.info(
                "Registered One Block+ tick handler. Total: {}",
                HANDLERS.size()
        );
    }

    /**
     * Выполняется один раз в конце каждого серверного тика.
     */
    private static void onEndServerTick(
            MinecraftServer server
    ) {

        ServerLevel overworld = server.overworld();

        // Загружаем состояние мира.
        OneBlockState state = OneBlockState.get(overworld);

        // Пока Java-движок выключен, игровые механики
        // продолжают выполняться оригинальными функциями.
        if (!state.isJavaEngineEnabled()) {
            return;
        }

        if (HANDLERS.isEmpty()) {
            return;
        }

        for (int i = 0; i < HANDLERS.size(); i++) {

            TickHandler handler = HANDLERS.get(i);

            try {

                handler.tick(overworld, state);

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "One Block+ tick handler failed: {}",
                        handler.getClass().getName(),
                        exception
                );
            }
        }
    }

    @FunctionalInterface
    public interface TickHandler {

        void tick(
                ServerLevel level,
                OneBlockState state
        );
    }
}
