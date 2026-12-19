package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class MonsterPartyManager {

    private static final String PARTY_TAG =
            "ija-a4-party";

    private static final String COUNTDOWN_OBJECTIVE =
            "ija-a4-monster-party-countdown";

    private record SpawnEvent(
            int countdown,
            String function
    ) {
    }

    private record PhaseSchedule(
            String tag,
            int duration,
            SpawnEvent[] events
    ) {
    }

    private static SpawnEvent event(
            int countdown,
            String function
    ) {
        return new SpawnEvent(
                countdown,
                "function ija-one-block:generated/monster-party/" + function
        );
    }

    private static PhaseSchedule phase(
            String tag,
            int duration,
            SpawnEvent... events
    ) {
        return new PhaseSchedule(
                tag,
                duration,
                events
        );
    }

    /*
     * Полное расписание Monster Party для фаз 3–10.
     *
     * Значения таймеров и порядок вызова мобов
     * соответствуют исходным функциям датапака.
     */
    private static final PhaseSchedule[] PHASES = {

            // Фаза 3.
            phase(
                    "ija-a4-party3",
                    235,
                    event(175, "03-00-stray"),
                    event(150, "03-01-zombie"),
                    event(125, "03-00-stray"),
                    event(100, "03-01-zombie")
            ),

            // Фаза 4.
            phase(
                    "ija-a4-party4",
                    260,
                    event(200, "04-02-guardian"),
                    event(175, "04-01-zombie-nautilus"),
                    event(150, "04-00-zombie-nautilus"),
                    event(125, "04-02-guardian"),
                    event(100, "04-02-guardian")
            ),

            // Фаза 5.
            phase(
                    "ija-a4-party5",
                    310,
                    event(250, "05-01-spider"),
                    event(225, "05-00-vex"),
                    event(200, "05-03-witch"),
                    event(175, "05-02-bogged"),
                    event(150, "05-00-vex"),
                    event(125, "05-01-spider"),
                    event(100, "05-00-vex")
            ),

            // Фаза 6.
            phase(
                    "ija-a4-party6",
                    285,
                    event(225, "06-02-vindicator"),
                    event(200, "06-00-husk"),
                    event(175, "06-01-pillager"),
                    event(150, "06-00-husk"),
                    event(125, "06-02-vindicator"),
                    event(100, "06-00-husk")
            ),

            // Фаза 7.
            phase(
                    "ija-a4-party7",
                    310,
                    event(250, "07-00-piglin-brute"),
                    event(225, "07-01-magma-cube"),
                    event(200, "07-03-ghast"),
                    event(175, "07-02-blaze"),
                    event(150, "07-01-magma-cube"),
                    event(125, "07-00-piglin-brute"),
                    event(100, "07-01-magma-cube")
            ),

            // Фаза 8.
            phase(
                    "ija-a4-party8",
                    360,
                    event(300, "08-01-slime"),
                    event(275, "08-02-phantom"),
                    event(250, "08-00-bee"),
                    event(225, "08-01-slime"),
                    event(200, "08-00-bee"),
                    event(175, "08-00-bee"),
                    event(150, "08-02-phantom"),
                    event(125, "08-01-slime"),
                    event(100, "08-00-bee")
            ),

            // Фаза 9.
            phase(
                    "ija-a4-party9",
                    360,
                    event(300, "09-00-silverfish"),
                    event(275, "09-02-cave-spider"),
                    event(250, "09-01-skeleton"),
                    event(225, "09-00-silverfish"),
                    event(200, "09-03-evoker"),
                    event(175, "09-01-skeleton"),
                    event(150, "09-02-cave-spider"),
                    event(125, "09-00-silverfish"),
                    event(100, "09-01-skeleton")
            ),

            // Фаза 10.
            phase(
                    "ija-a4-party10",
                    410,
                    event(350, "10-00-endermite"),
                    event(325, "10-01-enderman"),
                    event(300, "10-00-endermite"),
                    event(275, "10-00-endermite"),
                    event(250, "10-01-enderman"),
                    event(225, "10-02-shulker"),
                    event(200, "10-00-endermite"),
                    event(175, "10-00-endermite"),
                    event(150, "10-01-enderman"),
                    event(125, "10-00-endermite"),
                    event(100, "10-00-endermite")
            )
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
     * Выполняет один шаг Monster Party.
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

        ScoreAccess countdownScore =
                scoreboard.getOrCreatePlayerScore(
                        marker,
                        countdownObjective
                );

        int countdown = countdownScore.get();

        // Начало вечеринки.
        if (countdown == 0) {

            runFunction(
                    source,
                    "function ija-one-block:generated/monster-party/play-appearance-effects"
            );

            // Выбираем длительность по тегу текущей фазы.
            // При нескольких тегах сохраняется первая выбранная фаза.
            for (PhaseSchedule schedule : PHASES) {

                if (marker.entityTags().contains(schedule.tag())
                        && countdownScore.get() == 0) {

                    countdownScore.set(schedule.duration());
                }
            }

            countdown = countdownScore.get();
        }

        // Обработка событий текущей фазы.
        for (PhaseSchedule schedule : PHASES) {

            if (!marker.entityTags().contains(schedule.tag())) {
                continue;
            }

            for (SpawnEvent event : schedule.events()) {

                if (countdown == event.countdown()) {

                    runFunction(
                            source,
                            event.function()
                    );
                }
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

            for (PhaseSchedule schedule : PHASES) {
                marker.removeTag(schedule.tag());
            }
        }

        return 1;
    }

    /**
     * Вызывает существующую функцию датапака.
     *
     * Функции появления мобов пока сохраняются без изменений.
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