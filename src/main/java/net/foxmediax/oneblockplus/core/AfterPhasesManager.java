package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class AfterPhasesManager {

    private static final String BLOCK_TAG =
            "ija-a4-block";

    private static final String JAVA_MANAGED_TAG =
            "ija-a4-java-managed";

    private static final String PROCESSED_TAG =
            "ija-a4-afterphases-java-processed";

    private static final String COUNTER_OBJECTIVE =
            "ija-a4-counter";

    private static final String RANDOMIZER_OBJECTIVE =
            "ija-a4-afterphases-randomizer";

    private static final String NOBLOCK_COUNTDOWN_OBJECTIVE =
            "ija-a4-noblock-countdown";

    private static final String MONSTER_PARTY_ENABLED_OBJECTIVE =
            "ija-a4-monster-party-enabled";

    private static final String MONSTER_PARTY_COUNTDOWN_OBJECTIVE =
            "ija-a4-monster-party-countdown";

    private static boolean missingObjectivesLogged;

    private AfterPhasesManager() {
    }

    /**
     * Регистрирует Java-команду бесконечного режима.
     */
    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)
                                    .then(
                                            Commands.literal("afterphases")
                                                    .executes(context ->
                                                            execute(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java afterphases manager registered."
        );
    }

    /**
     * Выполняет бесконечный режим от имени маркера OneBlock.
     */
    private static int execute(CommandSourceStack source) {

        Entity marker = source.getEntity();

        if (marker == null
                || marker.getType() != EntityType.MARKER
                || !marker.entityTags().contains(BLOCK_TAG)
                || !marker.entityTags().contains(JAVA_MANAGED_TAG)) {

            return 0;
        }

        ServerLevel level = source.getLevel();

        Scoreboard scoreboard = level.getScoreboard();

        Objective counterObjective =
                scoreboard.getObjective(COUNTER_OBJECTIVE);

        Objective randomizerObjective =
                scoreboard.getObjective(RANDOMIZER_OBJECTIVE);

        Objective noBlockCountdownObjective =
                scoreboard.getObjective(NOBLOCK_COUNTDOWN_OBJECTIVE);

        if (counterObjective == null
                || randomizerObjective == null
                || noBlockCountdownObjective == null) {

            if (!missingObjectivesLogged) {

                OneBlockPlus.LOGGER.error(
                        "Afterphases manager: required scoreboard objectives are missing."
                );

                missingObjectivesLogged = true;
            }

            return 0;
        }

        missingObjectivesLogged = false;

        int counter = scoreboard.getOrCreatePlayerScore(
                marker,
                counterObjective
        ).get();

        /*
         * Первое достижение бесконечного режима.
         *
         * Исходное значение счётчика: 6250.
         */
        if (counter == 6250) {

            runCommand(
                    source,
                    "function ija-one-block:generated/helper/40"
            );

            runCommand(
                    source,
                    "execute as @a[distance=..200] run function ija-one-block:generated/helper/05 {music:\"music.credits\"}"
            );
        }

        /*
         * Первые десять блоков после завершения основных фаз
         * продолжают использовать таблицу случайных блоков
         * десятой фазы.
         *
         * В исходной функции здесь используется return.
         */
        if (counter <= 6259) {

            runCommand(
                    source,
                    "oneblockplus_internal random_block_10"
            );

            markProcessed(marker);

            return 1;
        }

        /*
         * Счётчик перед началом нового случайного режима.
         */
        ScoreAccess noBlockCountdownScore =
                scoreboard.getOrCreatePlayerScore(
                        marker,
                        noBlockCountdownObjective
                );

        int noBlockCountdown =
                noBlockCountdownScore.get() + 1;

        noBlockCountdownScore.set(noBlockCountdown);

        /*
         * Каждые десять блоков вызывается исходное
         * сообщение и дополнительная генерация блока.
         */
        if (noBlockCountdown == 10) {

            runCommand(
                    source,
                    "function ija-one-block:generated/helper/41"
            );

            markProcessed(marker);

            return 1;
        }

        /*
         * Случайное число от 1 до 400.
         */
        int randomizer =
                level.getRandom().nextInt(400) + 1;

        scoreboard.getOrCreatePlayerScore(
                marker,
                randomizerObjective
        ).set(randomizer);

        /*
         * 1–395: случайный блок десятой фазы.
         */
        if (randomizer >= 1 && randomizer <= 395) {

            runCommand(
                    source,
                    "oneblockplus_internal random_block_10"
            );
        }

        /*
         * 1–12: дополнительно появляется случайный моб.
         *
         * Этот диапазон пересекается с 1–395 намеренно:
         * блок и моб должны появляться одновременно.
         */
        if (randomizer >= 1 && randomizer <= 12) {

            runCommand(
                    source,
                    "oneblockplus_internal random_mob all"
            );
        }

        /*
         * 13: случайная Monster Party.
         *
         * Вечеринка запускается только тогда,
         * когда она включена и предыдущая завершена.
         */
        if (randomizer == 13) {

            tryStartRandomMonsterParty(
                    source,
                    scoreboard,
                    marker
            );
        }

        /*
         * 396: сундук строителя.
         */
        if (randomizer == 396) {

            createSpecialChest(
                    source,
                    "builder-all",
                    "13"
            );
        }

        /*
         * 397: музыкальный сундук.
         */
        if (randomizer == 397) {

            createSpecialChest(
                    source,
                    "musical",
                    "18"
            );
        }

        /*
         * 398: необычный сундук.
         */
        if (randomizer == 398) {

            createSpecialChest(
                    source,
                    "odd",
                    "22"
            );
        }

        /*
         * 399: редкий сундук.
         */
        if (randomizer == 399) {

            createSpecialChest(
                    source,
                    "rare",
                    "32"
            );
        }

        /*
         * 400: разнообразный сундук десятой фазы.
         */
        if (randomizer == 400) {

            createSpecialChest(
                    source,
                    "10-variety",
                    "10"
            );
        }

        markProcessed(marker);

        return 1;
    }

    /**
     * Проверяет настройки Monster Party и запускает
     * случайную вечеринку при выполнении условий.
     */
    private static void tryStartRandomMonsterParty(
            CommandSourceStack source,
            Scoreboard scoreboard,
            Entity marker
    ) {

        Objective enabledObjective =
                scoreboard.getObjective(
                        MONSTER_PARTY_ENABLED_OBJECTIVE
                );

        Objective countdownObjective =
                scoreboard.getObjective(
                        MONSTER_PARTY_COUNTDOWN_OBJECTIVE
                );

        if (enabledObjective == null
                || countdownObjective == null) {
            return;
        }

        ReadOnlyScoreInfo enabledInfo =
                scoreboard.getPlayerScoreInfo(
                        marker,
                        enabledObjective
                );

        ReadOnlyScoreInfo countdownInfo =
                scoreboard.getPlayerScoreInfo(
                        marker,
                        countdownObjective
                );

        /*
         * Отсутствие счёта не считается включённой
         * и готовой к запуску вечеринкой.
         */
        if (enabledInfo == null || countdownInfo == null) {
            return;
        }

        if (enabledInfo.value() != 2
                || countdownInfo.value() > 0) {
            return;
        }

        runCommand(
                source,
                "oneblockplus_internal monster_party_start_random"
        );
    }

    /**
     * Создаёт специальный сундук и запускает
     * соответствующее оформление.
     *
     * Названия, цвета, частицы и звук остаются
     * в проверенных локализованных helper-функциях.
     */
    private static void createSpecialChest(
            CommandSourceStack source,
            String lootTable,
            String helper
    ) {

        runCommand(
                source,
                "execute at @s run setblock ~ ~ ~ minecraft:chest[facing=east]{LootTable:\"ija-one-block:"
                        + lootTable
                        + "\"}"
        );

        runCommand(
                source,
                "function ija-one-block:generated/helper/"
                        + helper
        );
    }

    /**
     * Выполняет команду в исходном контексте маркера.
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
                    "Failed to execute afterphases command: {}",
                    command,
                    exception
            );
        }
    }

    /**
     * Помечает функцию как обработанную Java.
     *
     * Это предотвращает повторный запуск резервной
     * datapack-функции.
     */
    private static void markProcessed(Entity marker) {

        marker.addTag(PROCESSED_TAG);
    }
}