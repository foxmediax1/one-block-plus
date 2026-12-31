package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.List;

public final class MainSetupManager {

    private static final List<String> INITIALIZATION_COMMANDS =
            List.of(

                    "gamerule minecraft:command_block_output false",
                    "gamerule minecraft:log_admin_commands false",
                    "gamerule minecraft:send_command_feedback false",

                    "gamerule minecraft:universal_anger true",
                    "gamerule minecraft:forgive_dead_players true",

                    "scoreboard objectives add ija-a4-variable dummy",
                    "scoreboard objectives add ija-a4-counter dummy",
                    "scoreboard objectives add ija-a4-cooldown dummy",
                    "scoreboard objectives add ija-a4-afterphases-randomizer dummy",
                    "scoreboard objectives add ija-a4-random-mob-amount dummy",
                    "scoreboard objectives add ija-a4-random-mob-type dummy",
                    "scoreboard objectives add ija-a4-random-block-type dummy",
                    "scoreboard objectives add ija-a4-monster-party-random-type dummy",
                    "scoreboard objectives add ija-a4-villager-name dummy",

                    "scoreboard objectives add ija-a4-monster-party-enabled dummy",
                    "scoreboard objectives add ija-a4-monster-party-countdown dummy",
                    "scoreboard objectives add ija-a4-party-monster-time-left dummy",

                    "team add ija-a4-monster-party-team",
                    "team modify ija-a4-monster-party-team collisionRule never",
                    "team modify ija-a4-monster-party-team friendlyFire false",
                    "team modify ija-a4-monster-party-team seeFriendlyInvisibles true",

                    "scoreboard objectives add ija-a4-allmined dummy",
                    "scoreboard objectives add ija-a4-usermined dummy",
                    "scoreboard objectives setdisplay list ija-a4-usermined",

                    "function ija-one-block:generated/player/set-blocks-mined-display-name",

                    "scoreboard objectives add ija-a4-alldeath deathCount",
                    "scoreboard objectives add ija-a4-tempdeath deathCount",

                    "scoreboard objectives add ija-a4-persistent-barrier-counter dummy",
                    "scoreboard objectives add ija-a4-upgrade-seconds-left dummy",
                    "scoreboard objectives add ija-a4-upgrade-second-clock dummy",
                    "scoreboard objectives add ija-a4-end-portal-effects dummy",

                    "scoreboard objectives remove ija-a4-first-join-since-reload",
                    "scoreboard objectives add ija-a4-first-join-since-reload dummy",

                    // Объектив для определения выхода игрока.
                    "scoreboard objectives add ija-a4-left-game minecraft.custom:minecraft.leave_game",

                    // Прогресс прохождения приветственного экрана.
                    "scoreboard objectives add oneblockplus-welcome-step dummy",

                    // Состояние режима для административной панели.
                    "scoreboard objectives add oneblockplus-mode dummy",

                    "function ija-one-block:infinite-block/set-default-settings",

                    "oneblockplus_internal force_spawn_chunks"
            );

    private MainSetupManager() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .requires(source -> true)
                                    .then(
                                            Commands.literal("main_setup")
                                                    .executes(context ->
                                                            initializeWorld(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ Java main setup manager registered."
        );
    }

    private static int initializeWorld(
            CommandSourceStack source
    ) {

        int successfulCommands = 0;

        for (String command : INITIALIZATION_COMMANDS) {

            try {

                source.getServer()
                        .getCommands()
                        .performPrefixedCommand(
                                source,
                                command
                        );

                successfulCommands++;

            } catch (RuntimeException exception) {

                OneBlockPlus.LOGGER.error(
                        "Failed to execute world initialization command: {}",
                        command,
                        exception
                );
            }
        }

        /*
         * Восстанавливаем сохранённые настройки мира.
         *
         * Для нового мира commandFeedbackEnabled = false.
         * Если администратор ранее включил обратную связь,
         * сохранённое значение будет восстановлено.
         */
        try {

            OneBlockState state =
                    OneBlockState.get(source.getLevel());

            int modeValue =
                    state.isModeRunning() ? 1 : 0;

            source.getServer()
                    .getCommands()
                    .performPrefixedCommand(
                            source,
                            "scoreboard players set #mode oneblockplus-mode "
                                    + modeValue
                    );

            source.getServer()
                    .getCommands()
                    .performPrefixedCommand(
                            source,
                            "gamerule minecraft:send_command_feedback "
                                    + state.isCommandFeedbackEnabled()
                    );

        } catch (RuntimeException exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to restore One Block+ world settings.",
                    exception
            );
        }

        OneBlockPlus.LOGGER.info(
                "One Block+ world initialization completed. Executed {} commands.",
                successfulCommands
        );

        return 1;
    }
}