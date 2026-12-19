package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class PlayerMenuManager {

    private static final String TRIGGER_OBJECTIVE =
            "ija-a4-trigger";

    private static final String[] LANGUAGES = {
            "auto",
            "cs",
            "da",
            "de",
            "en",
            "es",
            "fa",
            "fr",
            "he",
            "hu",
            "it",
            "ja",
            "ko",
            "nl",
            "pl",
            "pt",
            "ru",
            "sk",
            "tr",
            "uk",
            "zhs",
            "zht"
    };

    private static final int[] PHASE_SKIP_COUNTERS = {
            0,
            48,
            283,
            674,
            1151,
            1704,
            2329,
            3075,
            3815,
            4590,
            5368,
            6249
    };

    private static boolean missingObjectiveLogged;

    private PlayerMenuManager() {
    }

    /**
     * Регистрация обработчика действий меню.
     */
    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)
                                    .then(
                                            Commands.literal("player_trigger")
                                                    .executes(context ->
                                                            handleTrigger(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java player menu manager registered."
        );
    }

    /**
     * Обрабатывает нажатие пункта меню.
     */
    private static int handleTrigger(
            CommandSourceStack source
    ) {

        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return 0;
        }

        Scoreboard scoreboard =
                source.getLevel().getScoreboard();

        Objective triggerObjective =
                scoreboard.getObjective(TRIGGER_OBJECTIVE);

        if (triggerObjective == null) {

            if (!missingObjectiveLogged) {
                OneBlockPlus.LOGGER.error(
                        "Player menu trigger objective is missing."
                );

                missingObjectiveLogged = true;
            }

            return 0;
        }

        ReadOnlyScoreInfo triggerInfo =
                scoreboard.getPlayerScoreInfo(
                        player,
                        triggerObjective
                );

        int trigger = triggerInfo == null
                ? 0
                : triggerInfo.value();

        if (trigger <= 0) {
            return 0;
        }

        String function = getFunctionForTrigger(trigger);

        if (function != null) {

            source.getServer()
                    .getCommands()
                    .performPrefixedCommand(
                            source,
                            function
                    );
        }

        // Повторно разрешаем игроку использовать trigger.
        source.getServer()
                .getCommands()
                .performPrefixedCommand(
                        source,
                        "scoreboard players enable @s ija-a4-trigger"
                );

        // Сбрасываем обработанное действие.
        ScoreAccess triggerScore =
                scoreboard.getOrCreatePlayerScore(
                        player,
                        triggerObjective
                );

        triggerScore.set(0);

        missingObjectiveLogged = false;

        return 1;
    }

    /**
     * Таблица соответствия всех 75 действий меню.
     */
    private static String getFunctionForTrigger(int trigger) {

        // Главные страницы меню.
        switch (trigger) {

            case 1:
                return "function ija-one-block:generated/menu/main";

            case 2:
                return "function ija-one-block:generated/menu/about";

            case 3:
                return "function ija-one-block:generated/menu/help-main";

            case 4:
                return "function ija-one-block:generated/menu/language";

            case 5:
                return adminDialog(
                        "ija-one-block:generated/menu/phase-skip"
                );

            case 6:
                return adminDialog(
                        "ija-one-block:generated/menu/portal-respawn"
                );

            case 7:
                return adminDialog(
                        "ija-one-block:monster-party/enable"
                );

            case 8:
                return adminDialog(
                        "ija-one-block:monster-party/disable"
                );

            default:
                break;
        }

        // Справочная информация по фазам.
        if (trigger >= 9 && trigger <= 19) {

            return "function ija-one-block:generated/menu/help-specific-phase";
        }

        // Переход к выбранной фазе.
        if (trigger >= 20 && trigger <= 31) {

            int index = trigger - 20;

            return "function ija-one-block:generated/helper/45 {score:"
                    + PHASE_SKIP_COUNTERS[index]
                    + "}";
        }

        // Выбор языка. Первая группа.
        if (trigger >= 32 && trigger <= 53) {

            int index = trigger - 32;

            return languageFunction(index);
        }

        // Выбор языка. Вторая группа.
        if (trigger >= 54 && trigger <= 75) {

            int index = trigger - 54;

            return languageFunction(index);
        }

        return null;
    }

    /**
     * Создаёт команду выбора языка.
     */
    private static String languageFunction(int index) {

        if (index < 0 || index >= LANGUAGES.length) {
            return null;
        }

        return "function ija-one-block:generated/helper/63 {definition:\""
                + LANGUAGES[index]
                + "\"}";
    }

    /**
     * Показывает подтверждение административного действия.
     */
    private static String adminDialog(String functionId) {

        return "function ija-one-block:generated/menu/show-admin-dialog "
                + "{c:\"function "
                + functionId
                + "\"}";
    }
}