
package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.List;

public final class MainSetupManager {

    private static final List<String> INITIALIZATION_COMMANDS =
            List.of(

                    // Игровые правила.
                    "gamerule minecraft:send_command_feedback true",
                    "gamerule minecraft:command_block_output false",
                    "gamerule minecraft:log_admin_commands false",
                    "gamerule minecraft:universal_anger true",
                    "gamerule minecraft:forgive_dead_players true",

                    // Основные scoreboard-цели.
                    "scoreboard objectives add ija-a4-variable dummy",
                    "scoreboard objectives add ija-a4-counter dummy",
                    "scoreboard objectives add ija-a4-cooldown dummy",
                    "scoreboard objectives add ija-a4-afterphases-randomizer dummy",
                    "scoreboard objectives add ija-a4-random-mob-amount dummy",
                    "scoreboard objectives add ija-a4-random-mob-type dummy",
                    "scoreboard objectives add ija-a4-random-block-type dummy",
                    "scoreboard objectives add ija-a4-monster-party-random-type dummy",
                    "scoreboard objectives add ija-a4-villager-name dummy",

                    // Monster Party.
                    "scoreboard objectives add ija-a4-monster-party-enabled dummy",
                    "scoreboard objectives add ija-a4-monster-party-countdown dummy",
                    "scoreboard objectives add ija-a4-party-monster-time-left dummy",

                    // Команда защитников Monster Party.
                    "team add ija-a4-monster-party-team",
                    "team modify ija-a4-monster-party-team collisionRule never",
                    "team modify ija-a4-monster-party-team friendlyFire false",
                    "team modify ija-a4-monster-party-team seeFriendlyInvisibles true",

                    // Статистика добычи блоков.
                    "scoreboard objectives add ija-a4-allmined dummy",
                    "scoreboard objectives add ija-a4-usermined dummy",
                    "scoreboard objectives setdisplay list ija-a4-usermined",

                    // Локализованное название статистики.
                    "function ija-one-block:generated/player/set-blocks-mined-display-name",

                    // Смерти и восстановление.
                    "scoreboard objectives add ija-a4-alldeath deathCount",
                    "scoreboard objectives add ija-a4-tempdeath deathCount",

                    // Остальные игровые системы.
                    "scoreboard objectives add ija-a4-persistent-barrier-counter dummy",
                    "scoreboard objectives add ija-a4-upgrade-seconds-left dummy",
                    "scoreboard objectives add ija-a4-upgrade-second-clock dummy",
                    "scoreboard objectives add ija-a4-end-portal-effects dummy",
                    "scoreboard objectives add ija-a4-trigger trigger",

                    // Сбрасываем признак первого входа после перезагрузки.
                    "scoreboard objectives remove ija-a4-first-join-since-reload",
                    "scoreboard objectives add ija-a4-first-join-since-reload dummy",

                    // Статистика выхода из мира.
                    "scoreboard objectives add ija-a4-left-game minecraft.custom:minecraft.leave_game",

                    // Счётчик режима после завершения фаз.
                    "scoreboard objectives add ija-a4-noblock-countdown dummy",

                    // Существующие настройки языка и Monster Party.
                    "function ija-one-block:infinite-block/set-default-settings",

                    // Принудительная загрузка стартовых чанков через Java.
                    "oneblockplus_internal force_spawn_chunks"
            );

    private MainSetupManager() {
    }

    /**
     * Регистрирует команду первоначальной настройки мира.
     */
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

    /**
     * Выполняет первоначальную настройку мира.
     *
     * Порядок команд сохранён таким же,
     * как в исходном main.mcfunction.
     */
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

        OneBlockPlus.LOGGER.info(
                "One Block+ world initialization completed. Executed {} commands.",
                successfulCommands
        );

        return 1;
    }
}
