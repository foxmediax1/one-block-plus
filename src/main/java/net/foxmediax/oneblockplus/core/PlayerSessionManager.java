
package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class PlayerSessionManager {

    private static final String JOINED_TAG =
            "ija-a4-joined";

    private static final String ON_LOAD_PROCESSED_TAG =
            "ija-a4-on-load-java-processed";

    private static final String ON_JOIN_PROCESSED_TAG =
            "ija-a4-on-join-java-processed";

    private static final String BLOCK_TAG =
            "ija-a4-block";

    private static final String USER_MINED_OBJECTIVE =
            "ija-a4-usermined";

    private static final String ALL_MINED_OBJECTIVE =
            "ija-a4-allmined";

    private static final String TRIGGER_OBJECTIVE =
            "ija-a4-trigger";

    private static final String FIRST_JOIN_OBJECTIVE =
            "ija-a4-first-join-since-reload";

    private static final String LEFT_GAME_OBJECTIVE =
            "ija-a4-left-game";

    private static boolean missingObjectivesLogged;

    private PlayerSessionManager() {
    }

    /**
     * Регистрирует команды обработки входа игрока.
     */
    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    var root = Commands.literal("oneblockplus_internal")
                            .requires(source -> true);

                    root.then(
                            Commands.literal("player_on_load")
                                    .executes(context ->
                                            onPlayerLoad(
                                                    context.getSource()
                                            )
                                    )
                    );

                    root.then(
                            Commands.literal("player_on_join")
                                    .executes(context ->
                                            onPlayerJoin(
                                                    context.getSource()
                                            )
                                    )
                    );

                    dispatcher.register(root);
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java player session manager registered."
        );
    }

    /**
     * Первичная обработка игрока.
     *
     * Аналог events/on-load.mcfunction.
     */
    private static int onPlayerLoad(
            CommandSourceStack source
    ) {

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return 0;
        }

        if (player.entityTags().contains(JOINED_TAG)) {
            return 0;
        }

        /*
         * Сначала помечаем игрока вошедшим,
         * чтобы функция не срабатывала повторно.
         */
        player.addTag(JOINED_TAG);

        /*
         * Точка возрождения игрока.
         */
        runCommand(
                source,
                "spawnpoint @s 0 61 0 90 50"
        );

        /*
         * Глобальная точка появления мира.
         */
        runCommand(
                source,
                "setworldspawn 0 61 0 90 50"
        );

        /*
         * Перемещение на стартовую площадку.
         */
        runCommand(
                source,
                "tp @s .5 61.3 .5 90 50"
        );

        player.addTag(ON_LOAD_PROCESSED_TAG);

        return 1;
    }

    /**
     * Повторная обработка при входе или перезагрузке мира.
     *
     * Аналог events/on-join.mcfunction.
     */
    private static int onPlayerJoin(
            CommandSourceStack source
    ) {

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return 0;
        }

        ServerLevel level = source.getLevel();

        Scoreboard scoreboard = level.getScoreboard();

        Objective userMinedObjective =
                scoreboard.getObjective(USER_MINED_OBJECTIVE);

        Objective allMinedObjective =
                scoreboard.getObjective(ALL_MINED_OBJECTIVE);

        Objective triggerObjective =
                scoreboard.getObjective(TRIGGER_OBJECTIVE);

        Objective firstJoinObjective =
                scoreboard.getObjective(FIRST_JOIN_OBJECTIVE);

        Objective leftGameObjective =
                scoreboard.getObjective(LEFT_GAME_OBJECTIVE);

        /*
         * Проверяем цели до отправки сообщений.
         * При их отсутствии функция сможет перейти
         * на резервную реализацию.
         */
        if (userMinedObjective == null
                || allMinedObjective == null
                || triggerObjective == null
                || firstJoinObjective == null
                || leftGameObjective == null) {

            if (!missingObjectivesLogged) {

                OneBlockPlus.LOGGER.error(
                        "Player session manager: scoreboard objectives are missing."
                );

                missingObjectivesLogged = true;
            }

            return 0;
        }

        /*
         * Приветствие One Block+.
         */
        runCommand(
                source,
                "function ija-one-block:generated/player/show-join-message"
        );

        /*
         * Проверяем, существует ли маркер OneBlock
         * с общим количеством добытых блоков >= 10.
         */
        boolean miningStatisticsAvailable =
                hasMiningStatistics(level, scoreboard, allMinedObjective);

        /*
         * Если игрок уже добывал блоки,
         * показываем его личную статистику.
         */
        if (miningStatisticsAvailable) {

            ReadOnlyScoreInfo userMinedInfo =
                    scoreboard.getPlayerScoreInfo(
                            player,
                            userMinedObjective
                    );

            int userMined = userMinedInfo == null
                    ? 0
                    : userMinedInfo.value();

            if (userMined >= 1) {

                runCommand(
                        source,
                        "function ija-one-block:generated/player/show-mining-message"
                );
            }
        }

        /*
         * Разрешаем игроку использовать trigger-меню.
         */
        runCommand(
                source,
                "scoreboard players enable @s ija-a4-trigger"
        );

        /*
         * Фиксируем завершение первой обработки после загрузки.
         */
        ScoreAccess firstJoinScore =
                scoreboard.getOrCreatePlayerScore(
                        player,
                        firstJoinObjective
                );

        firstJoinScore.set(1);

        /*
         * Сбрасываем статистику выхода из мира.
         */
        ScoreAccess leftGameScore =
                scoreboard.getOrCreatePlayerScore(
                        player,
                        leftGameObjective
                );

        leftGameScore.set(0);

        player.addTag(ON_JOIN_PROCESSED_TAG);

        missingObjectivesLogged = false;

        return 1;
    }

    /**
     * Проверяет, доступна ли общая статистика добычи.
     */
    private static boolean hasMiningStatistics(
            ServerLevel level,
            Scoreboard scoreboard,
            Objective allMinedObjective
    ) {

        for (Entity entity : level.getAllEntities()) {

            if (entity == null
                    || entity.getType() != EntityType.MARKER
                    || !entity.entityTags().contains(BLOCK_TAG)) {

                continue;
            }

            ReadOnlyScoreInfo allMinedInfo =
                    scoreboard.getPlayerScoreInfo(
                            entity,
                            allMinedObjective
                    );

            if (allMinedInfo != null
                    && allMinedInfo.value() >= 10) {

                return true;
            }
        }

        return false;
    }

    /**
     * Выполняет команду от имени игрока.
     *
     * Оставшиеся текстовые и локализационные функции
     * продолжают использовать исходный datapack.
     */
    private static void runCommand(
            CommandSourceStack source,
            String command
    ) {

        try {

            source.getServer()
                    .getCommands()
                    .performPrefixedCommand(
                            source,
                            command
                    );

        } catch (RuntimeException exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to execute player session command: {}",
                    command,
                    exception
            );
        }
    }
}
