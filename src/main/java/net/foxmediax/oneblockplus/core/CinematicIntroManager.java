package net.foxmediax.oneblockplus.core;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import net.foxmediax.oneblockplus.OneBlockPlus;

import java.util.List;

public final class CinematicIntroManager {

    private static final Identifier PREVIEW_FUNCTION =
            Identifier.fromNamespaceAndPath(
                    "one-block-plus",
                    "cinematic/intro/preview_start"
            );

    private static final List<Identifier> REQUIRED_FUNCTIONS =
            List.of(

                    PREVIEW_FUNCTION,

                    functionId("world_prepare"),

                    functionId("reset_fixed_layout"),

                    functionId("build_landscape"),

                    functionId("build_cliffs"),

                    functionId("build_village"),

                    functionId("build_gardens"),

                    functionId("build_meadow"),

                    functionId("build_life"),

                    functionId("build_details")
            );

    private CinematicIntroManager() {
    }

    private static Identifier functionId(
            String path
    ) {

        return Identifier.fromNamespaceAndPath(
                "one-block-plus",
                "cinematic/intro/" + path
        );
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

        MinecraftServer server =
                source.getServer();

        if (!server.isSingleplayer()) {

            source.sendFailure(
                    Component.literal(
                            "Cinematic scene preview is currently available only in singleplayer."
                    )
            );

            return 0;
        }

        try {

            /*
             * Проверяем всю цепочку построения,
             * чтобы не запускать неполный макет.
             */
            for (Identifier functionId : REQUIRED_FUNCTIONS) {

                if (server.getFunctions()
                        .get(functionId)
                        .isEmpty()) {

                    OneBlockPlus.LOGGER.error(
                            "Required cinematic function is not loaded: {}",
                            functionId
                    );

                    source.sendFailure(
                            Component.literal(
                                    "One Block+: function is missing or failed to load: "
                                            + functionId
                            )
                    );

                    return 0;
                }
            }

            var function =
                    server.getFunctions()
                            .get(PREVIEW_FUNCTION)
                            .orElseThrow();

            server.getFunctions().execute(
                    function,
                    source
            );

            source.sendSuccess(
                    () -> Component.literal(
                            "One Block+: построение фиксированной деревни запущено."
                    ),
                    false
            );

            OneBlockPlus.LOGGER.info(
                    "Fixed cinematic village preview started by {}.",
                    player.getName().getString()
            );

            return 1;

        } catch (RuntimeException exception) {

            OneBlockPlus.LOGGER.error(
                    "Failed to start fixed cinematic scene preview.",
                    exception
            );

            source.sendFailure(
                    Component.literal(
                            "Failed to start cinematic scene. Check latest.log."
                    )
            );

            return 0;
        }
    }
}