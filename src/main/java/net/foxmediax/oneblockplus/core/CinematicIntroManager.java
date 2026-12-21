
package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import net.foxmediax.oneblockplus.OneBlockPlus;

public final class CinematicIntroManager {

    private static final Identifier PREVIEW_FUNCTION =
            Identifier.fromNamespaceAndPath(
                    "one-block-plus",
                    "cinematic/intro/preview_start"
            );

    private CinematicIntroManager() {
    }

    public static void register() {

        CommandRegistrationCallback.EVENT.register(
                (dispatcher, registryAccess, environment) -> {

                    dispatcher.register(
                            Commands.literal("oneblockplus_internal")
                                    .then(
                                            Commands.literal("cinematic_scene_preview")
                                                    .requires(
                                                            Commands.hasPermission(
                                                                    Commands.LEVEL_GAMEMASTERS
                                                            )
                                                    )
                                                    .executes(context ->
                                                            previewScene(
                                                                    context.getSource()
                                                            )
                                                    )
                                    )
                    );
                }
        );

        OneBlockPlus.LOGGER.info(
                "One Block+ cinematic intro manager registered."
        );
    }

    /**
     * Запускает предварительное построение
     * окружения первой катсцены.
     */
    private static int previewScene(
            CommandSourceStack source
    ) {

        if (!(source.getEntity() instanceof ServerPlayer player)) {

            source.sendFailure(
                    Component.literal(
                            "This command can only be used by a player."
                    )
            );

            return 0;
        }

        MinecraftServer server = source.getServer();

        if (!server.isSingleplayer()) {

            source.sendFailure(
                    Component.literal(
                            "Cinematic scene preview is currently available only in singleplayer."
                    )
            );

            return 0;
        }

        try {

            var function = server
                    .getFunctions()
                    .get(PREVIEW_FUNCTION);

            if (function.isEmpty()) {

                OneBlockPlus.LOGGER.error(
                        "Cinematic intro function was not found: {}",
                        PREVIEW_FUNCTION
                );

                source.sendFailure(
                        Component.literal(
                                "One Block+: intro function was not found. Check datapack resources."
                        )
                );

                return 0;
            }

            server.getFunctions().execute(
                    function.get(),
                    source
            );

            source.sendSuccess(
                    () -> Component.literal(
                            "One Block+: cinematic village generation started."
                    ),
                    false
            );

            OneBlockPlus.LOGGER.info(
                    "Cinematic scene preview started by {}.",
                    player.getName().getString()
            );

            return 1;

        } catch (RuntimeException exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to start cinematic scene preview.",
                    exception
            );

            source.sendFailure(
                    Component.literal(
                            "Failed to generate cinematic scene. Check latest.log."
                    )
            );

            return 0;
        }
    }
}
