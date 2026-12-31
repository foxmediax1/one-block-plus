package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class OneBlockMapResetManager {

    private static final double SPAWN_X = 0.5D;
    private static final double SPAWN_Y = 61.3D;
    private static final double SPAWN_Z = 0.5D;

    private static final float SPAWN_YAW = 90.0F;
    private static final float SPAWN_PITCH = 50.0F;

    /*
     * 20 тиков занимает финальное белое раскрытие.
     * 30 тиков дают небольшой запас на синхронизацию.
     */
    private static final int POST_INTRO_REVEAL_TICKS = 30;

    private static final String MODE_OBJECTIVE =
            "oneblockplus-mode";

    private static final String MODE_PLAYER =
            "#mode";

    private static final Map<UUID, PendingStart> PENDING_STARTS =
            new HashMap<>();

    private static boolean tickRegistered;

    private static final List<String> RESET_COMMANDS =
            List.of(

                    // Удаляем старый стартовый блок и его маркер.
                    "kill @e[tag=ija-a4-block]",

                    // Удаляем старые декоративные маркеры и сообщения.
                    "kill @e[tag=ija-a4-chest]",
                    "kill @e[tag=ija-a4-upgrade-message]",
                    "kill @e[tag=ija-a4-upgrade-counter]",
                    "kill @e[tag=ija-a4-text]",

                    // Возвращаем стартовый блок.
                    "setblock 0 60 0 minecraft:grass_block",
                    "summon minecraft:marker 0 60 0 {Tags:[\"ija-a4-block\"]}",

                    // Обнуляем счётчик и таймеры нового маркера.
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-counter 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-allmined 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-cooldown 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-upgrade-seconds-left 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-upgrade-second-clock 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-persistent-barrier-counter 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-monster-party-countdown 0",
                    "scoreboard players set @e[tag=ija-a4-block] ija-a4-end-portal-effects 0",

                    // Обнуляем статистику игроков.
                    "scoreboard players set @a ija-a4-usermined 0",
                    "scoreboard players set @a ija-a4-tempdeath 0",
                    "scoreboard players set @a ija-a4-alldeath 0",
                    "scoreboard players set @a ija-a4-left-game 0",
                    "scoreboard players set @a ija-a4-first-join-since-reload 1",

                    /*
                     * Режим остаётся на паузе.
                     * Его запуск выполнится после финального раскрытия.
                     */
                    "scoreboard players set #mode oneblockplus-mode 0",

                    // Возвращаем начало дня и обычную скорость времени.
                    "time rate 1",
                    "time set 0",
                    "weather clear",

                    "gamerule minecraft:advance_time true",
                    "gamerule minecraft:advance_weather true",
                    "gamerule minecraft:spawn_mobs true",

                    // Возвращаем стартовые координаты мира.
                    "setworldspawn 0 61 0 90 50",
                    "spawnpoint @a 0 61 0 90 50"
            );

    private OneBlockMapResetManager() {
    }

    private static final class PendingStart {

        private final ServerLevel level;

        private int remainingTicks;

        private PendingStart(
                ServerLevel level,
                int remainingTicks
        ) {

            this.level = level;

            this.remainingTicks = remainingTicks;
        }
    }

    /**
     * Регистрирует обработчик отложенного запуска.
     */
    private static void ensureTickRegistered() {

        if (tickRegistered) {
            return;
        }

        ServerTickEvents.END_SERVER_TICK.register(
                OneBlockMapResetManager::tickPendingStarts
        );

        tickRegistered = true;
    }

    /**
     * При первом приветствии переводит режим на паузу.
     *
     * Это предотвращает запуск игровых механизмов,
     * пока игрок проходит приветствие и кат-сцену.
     */
    public static void pauseForIntro(
            ServerPlayer player
    ) {

        if (!(player.level() instanceof ServerLevel level)
                || !level.dimension().equals(Level.OVERWORLD)) {

            return;
        }

        ensureTickRegistered();

        OneBlockState state =
                OneBlockState.get(level);

        state.setModeStatus(
                OneBlockState.MODE_PAUSED
        );

        setModeScore(
                level,
                0
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ paused until the intro sequence is completed."
        );
    }

    /**
     * Полностью сбрасывает карту после вступительной кат-сцены.
     *
     * Игрок пока остаётся в наблюдателе.
     * Запуск режима и переход в выживание произойдут отдельно.
     */
    public static void resetAfterCinematic(
            ServerPlayer player
    ) {

        if (!(player.level() instanceof ServerLevel level)
                || !level.dimension().equals(Level.OVERWORLD)) {

            OneBlockPlus.LOGGER.warn(
                    "One Block+ map reset skipped: player is not in the overworld."
            );

            return;
        }

        ensureTickRegistered();

        /*
         * Сбрасываем сохранённое Java-состояние.
         *
         * Настройки blockCounterVisible и
         * commandFeedbackEnabled не меняются.
         */
        OneBlockState state =
                OneBlockState.get(level);

        state.setBlockCounter(0);

        state.setTotalBlocksMined(0);

        state.setCooldownTicks(0);

        state.setUpgradeSecondsLeft(0);

        state.setUpgradeSecondClock(0);

        state.setPersistentBarrierTicks(0);

        state.setMonsterPartyCountdown(0);

        state.setEndPortalEffects(0);

        /*
         * Пока белый переход не завершён, режим выключен.
         */
        state.setModeStatus(
                OneBlockState.MODE_PAUSED
        );

        state.setJavaEngineEnabled(true);

        /*
         * Выполняем команды в основном измерении.
         */
        var source =
                level.getServer()
                        .createCommandSourceStack()
                        .withLevel(level)
                        .withPosition(
                                new Vec3(
                                        0.0D,
                                        60.0D,
                                        0.0D
                                )
                        )
                        .withPermission(
                                PermissionSet.ALL_PERMISSIONS
                        );

        for (String command : RESET_COMMANDS) {

            try {

                level.getServer()
                        .getCommands()
                        .performPrefixedCommand(
                                source,
                                command
                        );

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Failed to execute One Block+ reset command: {}",
                        command,
                        exception
                );
            }
        }

        /*
         * Синхронизируем scoreboard с сохранённым состоянием.
         */
        setModeScore(
                level,
                0
        );

        /*
         * Восстанавливаем выбранную настройку обратной связи.
         */
        runCommand(
                level,
                "gamerule minecraft:send_command_feedback "
                        + state.isCommandFeedbackEnabled()
        );

        /*
         * Показываем стартовый блок, но пока не разрешаем играть.
         */
        player.setGameMode(
                GameType.SPECTATOR
        );

        player.teleportTo(
                level,
                SPAWN_X,
                SPAWN_Y,
                SPAWN_Z,
                Set.of(),
                SPAWN_YAW,
                SPAWN_PITCH,
                true
        );

        player.setDeltaMovement(Vec3.ZERO);

        /*
         * Только после окончания белого раскрытия
         * разрешим запуск обычного режима.
         */
        PENDING_STARTS.put(
                player.getUUID(),
                new PendingStart(
                        level,
                        POST_INTRO_REVEAL_TICKS
                )
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ world reset completed. Waiting {} ticks before starting the game.",
                POST_INTRO_REVEAL_TICKS
        );
    }

    /**
     * Отсчитывает время финального перехода.
     */
    private static void tickPendingStarts(
            MinecraftServer server
    ) {

        Iterator<Map.Entry<UUID, PendingStart>> iterator =
                PENDING_STARTS.entrySet().iterator();

        while (iterator.hasNext()) {

            Map.Entry<UUID, PendingStart> entry =
                    iterator.next();

            UUID playerId =
                    entry.getKey();

            PendingStart pending =
                    entry.getValue();

            pending.remainingTicks--;

            if (pending.remainingTicks > 0) {
                continue;
            }

            ServerLevel level =
                    pending.level;

            OneBlockState state =
                    OneBlockState.get(level);

            /*
             * Не перезаписываем остановленный администратором режим.
             */
            if (state.getModeStatus()
                    == OneBlockState.MODE_PAUSED) {

                state.setModeStatus(
                        OneBlockState.MODE_RUNNING
                );

                setModeScore(
                        level,
                        1
                );
            }

            ServerPlayer player =
                    server.getPlayerList()
                            .getPlayer(playerId);

            /*
             * Игрок получает выживание только после завершения перехода.
             */
            if (player != null
                    && player.level() == level) {

                player.setGameMode(
                        GameType.SURVIVAL
                );

                player.setDeltaMovement(Vec3.ZERO);
            }

            OneBlockPlus.LOGGER.info(
                    "One Block+ intro reveal completed. Game mode released for {}.",
                    player == null ? playerId : player.getName().getString()
            );

            iterator.remove();
        }
    }

    /**
     * Обновляет scoreboard-состояние режима.
     */
    private static void setModeScore(
            ServerLevel level,
            int value
    ) {

        if (level.getScoreboard()
                .getObjective(MODE_OBJECTIVE) == null) {

            return;
        }

        runCommand(
                level,
                "scoreboard players set "
                        + MODE_PLAYER
                        + " "
                        + MODE_OBJECTIVE
                        + " "
                        + value
        );
    }

    private static void runCommand(
            ServerLevel level,
            String command
    ) {

        var source =
                level.getServer()
                        .createCommandSourceStack()
                        .withLevel(level)
                        .withPosition(
                                new Vec3(
                                        0.0D,
                                        60.0D,
                                        0.0D
                                )
                        )
                        .withPermission(
                                PermissionSet.ALL_PERMISSIONS
                        );

        try {

            level.getServer()
                    .getCommands()
                    .performPrefixedCommand(
                            source,
                            command
                    );

        } catch (RuntimeException exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to execute One Block+ command: {}",
                    command,
                    exception
            );
        }
    }
}