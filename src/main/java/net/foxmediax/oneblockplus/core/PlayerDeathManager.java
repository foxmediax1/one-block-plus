
package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.List;

public final class PlayerDeathManager {

    private static final String IS_DEAD_TAG =
            "ija-a4-isdead";

    private static final String ALL_DEATH_OBJECTIVE =
            "ija-a4-alldeath";

    private static final String TEMP_DEATH_OBJECTIVE =
            "ija-a4-tempdeath";

    private static boolean missingObjectivesLogged;

    private PlayerDeathManager() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)
                                    .then(
                                            Commands.literal("player_death_tick")
                                                    .executes(context ->
                                                            processDeaths(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java player death manager registered."
        );
    }

    /**
     * Перенесённая обработка смерти из loop.mcfunction.
     */
    private static int processDeaths(
            CommandSourceStack source
    ) {

        ServerLevel level = source.getLevel();

        Scoreboard scoreboard = level.getScoreboard();

        Objective allDeathObjective =
                scoreboard.getObjective(ALL_DEATH_OBJECTIVE);

        Objective tempDeathObjective =
                scoreboard.getObjective(TEMP_DEATH_OBJECTIVE);

        if (allDeathObjective == null
                || tempDeathObjective == null) {

            if (!missingObjectivesLogged) {

                OneBlockPlus.LOGGER.error(
                        "Player death manager: scoreboard objectives are missing."
                );

                missingObjectivesLogged = true;
            }

            runLegacyFallback(source);
            return 0;
        }

        missingObjectivesLogged = false;

        List<ServerPlayer> players =
                source.getServer()
                        .getPlayerList()
                        .getPlayers();

        /*
         * 1. Аналог:
         *
         * tag @a[
         *   scores={
         *     ija-a4-tempdeath=1..,
         *     ija-a4-alldeath=..3
         *   }
         * ] add ija-a4-isdead
         */
        for (ServerPlayer player : players) {

            int tempDeath = getScore(
                    scoreboard,
                    player,
                    tempDeathObjective
            );

            int allDeath = getScore(
                    scoreboard,
                    player,
                    allDeathObjective
            );

            if (tempDeath >= 1 && allDeath <= 3) {

                player.addTag(IS_DEAD_TAG);
            }
        }

        /*
         * 2. Аналог:
         *
         * tag @e[
         *   type=minecraft:player,
         *   tag=ija-a4-isdead
         * ] remove ija-a4-isdead
         *
         * Сохраняем исходный порядок операций.
         */
        for (ServerPlayer player : players) {

            if (player.entityTags().contains(IS_DEAD_TAG)) {

                player.removeTag(IS_DEAD_TAG);
            }
        }

        /*
         * 3. Выдаём набор игрокам с временной смертью,
         * если общее количество смертей не превышает три.
         *
         * Команда выполняется от имени каждого игрока.
         * Существующий PlayerRecoveryManager остаётся
         * ответственным за сам набор и keepInventory.
         */
        runCommand(
                source,
                "execute as @a[tag=!ija-a4-isdead,"
                        + "scores={ija-a4-tempdeath=1..,"
                        + "ija-a4-alldeath=..3}] "
                        + "at @s run oneblockplus_internal recovery_kit"
        );

        /*
         * 4. Сопротивление на семь секунд.
         *
         * Эффект выдаётся всем игрокам с tempdeath >= 1,
         * независимо от количества смертей.
         */
        runCommand(
                source,
                "effect give @a[scores={ija-a4-tempdeath=1..}] "
                        + "minecraft:resistance 7 4 true"
        );

        /*
         * 5. Сбрасываем временный счётчик смерти.
         *
         * Общий счётчик смертей остаётся без изменений,
         * кроме корректировки внутри PlayerRecoveryManager
         * при keepInventory и режиме наблюдателя.
         */
        for (ServerPlayer player : players) {

            if (player.entityTags().contains(IS_DEAD_TAG)) {
                continue;
            }

            int tempDeath = getScore(
                    scoreboard,
                    player,
                    tempDeathObjective
            );

            if (tempDeath < 1) {
                continue;
            }

            ScoreAccess tempDeathScore =
                    scoreboard.getOrCreatePlayerScore(
                            player,
                            tempDeathObjective
                    );

            tempDeathScore.set(0);
        }

        return 1;
    }

    /**
     * Безопасно читает значение scoreboard.
     */
    private static int getScore(
            Scoreboard scoreboard,
            ServerPlayer player,
            Objective objective
    ) {

        ReadOnlyScoreInfo scoreInfo =
                scoreboard.getPlayerScoreInfo(
                        player,
                        objective
                );

        return scoreInfo == null
                ? 0
                : scoreInfo.value();
    }

    /**
     * Резервный вариант при отсутствии scoreboard-целей.
     */
    private static void runLegacyFallback(
            CommandSourceStack source
    ) {

        runCommand(
                source,
                "tag @a[scores={ija-a4-tempdeath=1..,"
                        + "ija-a4-alldeath=..3}] add ija-a4-isdead"
        );

        runCommand(
                source,
                "tag @e[type=minecraft:player,"
                        + "tag=ija-a4-isdead] remove ija-a4-isdead"
        );

        runCommand(
                source,
                "execute as @a[tag=!ija-a4-isdead,"
                        + "scores={ija-a4-tempdeath=1..,"
                        + "ija-a4-alldeath=..3}] "
                        + "at @s run oneblockplus_internal recovery_kit"
        );

        runCommand(
                source,
                "effect give @a[scores={ija-a4-tempdeath=1..}] "
                        + "minecraft:resistance 7 4 true"
        );

        runCommand(
                source,
                "scoreboard players set @a[tag=!ija-a4-isdead,"
                        + "scores={ija-a4-tempdeath=1..}] "
                        + "ija-a4-tempdeath 0"
        );
    }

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
                    "Failed to execute player death command: {}",
                    command,
                    exception
            );
        }
    }
}
