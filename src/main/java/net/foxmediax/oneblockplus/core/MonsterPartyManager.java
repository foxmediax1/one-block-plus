package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class MonsterPartyManager {

    private static final String PARTY_TAG =
            "ija-a4-party";

    private static final String COUNTDOWN_OBJECTIVE =
            "ija-a4-monster-party-countdown";

    private static final String[] PARTY_TAGS = {
            "ija-a4-party3",
            "ija-a4-party4",
            "ija-a4-party5",
            "ija-a4-party6",
            "ija-a4-party7",
            "ija-a4-party8",
            "ija-a4-party9",
            "ija-a4-party10"
    };

    private static final String[] PARTY_FUNCTIONS = {
            "function ija-one-block:generated/monster-party/03-manager",
            "function ija-one-block:generated/monster-party/04-manager",
            "function ija-one-block:generated/monster-party/05-manager",
            "function ija-one-block:generated/monster-party/06-manager",
            "function ija-one-block:generated/monster-party/07-manager",
            "function ija-one-block:generated/monster-party/08-manager",
            "function ija-one-block:generated/monster-party/09-manager",
            "function ija-one-block:generated/monster-party/10-manager"
    };

    private static boolean missingObjectiveLogged;

    private MonsterPartyManager() {
    }

    /**
     * Регистрирует Java-команду управления Monster Party.
     */
    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)
                                    .then(
                                            Commands.literal("monster_party_tick")
                                                    .executes(context ->
                                                            tick(context.getSource())
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java Monster Party manager registered."
        );
    }

    /**
     * Обрабатывает очередной шаг Monster Party.
     *
     * Вызывается из datapack-функции в контексте маркера
     * бесконечного блока.
     */
    private static int tick(CommandSourceStack source) {

        Entity marker = source.getEntity();

        if (marker == null
                || !marker.entityTags().contains(PARTY_TAG)) {
            return 0;
        }

        Scoreboard scoreboard =
                source.getLevel().getScoreboard();

        Objective countdownObjective =
                scoreboard.getObjective(COUNTDOWN_OBJECTIVE);

        if (countdownObjective == null) {

            if (!missingObjectiveLogged) {
                OneBlockPlus.LOGGER.error(
                        "Monster Party countdown objective is missing."
                );

                missingObjectiveLogged = true;
            }

            return 0;
        }

        missingObjectiveLogged = false;

        ReadOnlyScoreInfo countdownInfo =
                scoreboard.getPlayerScoreInfo(
                        marker,
                        countdownObjective
                );

        int countdown = countdownInfo == null
                ? 0
                : countdownInfo.value();

        // Начало вечеринки: звуковой и текстовый сигналы.
        if (countdown == 0) {

            runFunction(
                    source,
                    "function ija-one-block:generated/monster-party/play-appearance-effects"
            );
        }

        // Запуск расписания мобов для выбранной фазы.
        for (int i = 0; i < PARTY_TAGS.length; i++) {

            if (marker.entityTags().contains(PARTY_TAGS[i])) {

                runFunction(
                        source,
                        PARTY_FUNCTIONS[i]
                );
            }
        }

        // Дополнительный звук на отметке 75 тиков.
        if (countdown == 75) {

            runCommand(
                    source,
                    "playsound minecraft:block.respawn_anchor.set_spawn master @a[distance=..35] ~ ~ ~ 1 .5 1"
            );
        }

        // Завершение вечеринки.
        if (countdown == 1) {

            marker.removeTag(PARTY_TAG);

            for (String tag : PARTY_TAGS) {
                marker.removeTag(tag);
            }
        }

        return 1;
    }

    /**
     * Выполняет существующую функцию датапака.
     *
     * Это сохраняет оригинальные таблицы мобов,
     * их экипировку и специальные эффекты.
     */
    private static void runFunction(
            CommandSourceStack source,
            String function
    ) {

        runCommand(source, function);
    }

    /**
     * Выполняет команду в исходном контексте маркера.
     */
    private static void runCommand(
            CommandSourceStack source,
            String command
    ) {

        source.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        command
                );
    }
}