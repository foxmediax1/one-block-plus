package net.foxmediax1.oneblockplus.core;

import net.foxmediax1.oneblockplus.OneBlockPlus;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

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
     * Регистрация серверного обработчика.
     */
    public static void register() {

        if (registered) {
            return;
        }

        registered = true;

        ServerTickEvents.START_SERVER_TICK.register(
                OneBlockTickManager::onStartServerTick
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ server tick manager initialized."
        );
    }

    /**
     * Регистрация игровой системы.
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
     * Основной серверный цикл.
     */
    private static void onStartServerTick(
            MinecraftServer server
    ) {

        ServerLevel overworld = server.overworld();

        OneBlockState state =
                OneBlockState.get(overworld);

        // Автоматически определяем One Block-мир.
        if (!state.isJavaEngineEnabled()) {

            if (!containsOneBlockMarker(overworld)) {
                return;
            }

            state.setJavaEngineEnabled(true);

            OneBlockPlus.LOGGER.info(
                    "One Block+ Java engine enabled for this world."
            );
        }

        /*
         * Пауза или остановка режима:
         * не выполняем игровые Java-обработчики.
         */
        if (!state.isModeRunning()) {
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

    /**
     * Проверка наличия маркера бесконечного блока.
     */
    private static boolean containsOneBlockMarker(
            ServerLevel level
    ) {

        for (Entity entity : level.getAllEntities()) {

            if (entity == null) {
                continue;
            }

            if (entity.getType() == EntityType.MARKER
                    && entity.entityTags().contains("ija-a4-block")) {

                return true;
            }
        }

        return false;
    }

    @FunctionalInterface
    public interface TickHandler {

        void tick(
                ServerLevel level,
                OneBlockState state
        );
    }
}